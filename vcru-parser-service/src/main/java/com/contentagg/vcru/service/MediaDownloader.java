package com.contentagg.vcru.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Downloads images from HTTP URLs and uploads to MinIO.
 * 
 * Copied from telegram-parser-service/MediaDownloader.java
 * 
 * Key differences:
 * - TDLib file download → HTTP GET request
 * - TdApi.File → String URL
 * - telegram-media bucket → vcru-media bucket
 * 
 * Reference: vcru_parser.py lines 92-127
 */
@Service
public class MediaDownloader {

    private static final Logger log = LoggerFactory.getLogger(MediaDownloader.class);

    private final MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    @Value("${vcru.html.user-agent}")
    private String userAgent;

    public MediaDownloader(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    /**
     * Download images from URLs and upload to MinIO.
     * 
     * @param imageUrls List of image URLs
     * @param articleId Article ID (for MinIO path)
     * @return List of MinIO paths
     */
    public List<String> downloadImages(List<String> imageUrls, String articleId) {
        List<String> mediaPaths = new ArrayList<>();

        for (String imageUrl : imageUrls) {
            try {
                String minioPath = downloadAndUpload(imageUrl, articleId);
                mediaPaths.add(minioPath);
            } catch (Exception e) {
                log.error("Failed to download image {}: {}", imageUrl, e.getMessage());
                // Continue with other images
            }
        }

        return mediaPaths;
    }

    /**
     * Download image from URL and upload to MinIO.
     * 
     * @param imageUrl Image URL
     * @param articleId Article ID
     * @return MinIO path
     */
    private String downloadAndUpload(String imageUrl, String articleId) throws Exception {
        log.debug("Downloading image: {}", imageUrl);

        // Download image via HTTP
        byte[] imageData = downloadImage(imageUrl);

        if (imageData == null || imageData.length == 0) {
            throw new RuntimeException("Downloaded image is empty");
        }

        // Generate MinIO path
        String extension = getFileExtension(imageUrl);
        String urlHash = generateUrlHash(imageUrl);
        String minioPath = String.format(
                "vcru/%s/image_%s%s",
                articleId, urlHash, extension
        );

        // Upload to MinIO
        try (InputStream inputStream = new ByteArrayInputStream(imageData)) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(minioPath)
                            .stream(inputStream, imageData.length, -1)
                            .contentType(getContentType(extension))
                            .build()
            );
        }

        log.info("Uploaded to MinIO: {} ({} bytes)", minioPath, imageData.length);
        return minioPath;
    }

    /**
     * Download image from URL via HTTP GET.
     * 
     * Reference: vcru_parser.py lines 115-120
     */
    private byte[] downloadImage(String imageUrl) throws Exception {
        URL url = new URL(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", userAgent);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new RuntimeException("HTTP " + responseCode + " for URL: " + imageUrl);
        }

        try (InputStream inputStream = connection.getInputStream()) {
            return inputStream.readAllBytes();
        } finally {
            connection.disconnect();
        }
    }

    /**
     * Extract file extension from URL.
     * 
     * Example: "https://vcru.com/images/photo.jpg" → ".jpg"
     * 
     * Reference: vcru_parser.py lines 105-106
     */
    private String getFileExtension(String imageUrl) {
        try {
            Path path = Paths.get(new URL(imageUrl).getPath());
            String filename = path.getFileName().toString();
            int dotIndex = filename.lastIndexOf('.');
            if (dotIndex > 0 && dotIndex < filename.length() - 1) {
                return filename.substring(dotIndex);
            }
        } catch (Exception e) {
            log.debug("Failed to extract extension from URL: {}", imageUrl);
        }
        return ".jpg";  // Default to .jpg
    }

    /**
     * Generate hash from URL for unique filename.
     * 
     * Reference: vcru_parser.py lines 108-110
     */
    private String generateUrlHash(String url) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] hash = digest.digest(url.getBytes());
            
            StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < Math.min(hash.length, 5); i++) {  // First 10 hex chars
                String hex = Integer.toHexString(0xff & hash[i]);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return String.valueOf(url.hashCode());
        }
    }

    /**
     * Determine MIME type from file extension.
     */
    private String getContentType(String extension) {
        return switch (extension.toLowerCase()) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            case ".svg" -> "image/svg+xml";
            default -> "application/octet-stream";
        };
    }
}
