package com.contentagg.rss.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import com.contentagg.rss.config.RssProperties;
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
 * Copied from habr-parser-service/MediaDownloader.java
 * Changes:
 * - habr-media bucket → rss-media bucket
 * - habr/ prefix → rss/ prefix
 */
@Service
public class MediaDownloader {

    private static final Logger log = LoggerFactory.getLogger(MediaDownloader.class);

    private final MinioClient minioClient;
    private final RssProperties properties;

    @Value("${minio.bucket-name}")
    private String bucketName;

    public MediaDownloader(MinioClient minioClient, RssProperties properties) {
        this.minioClient = minioClient;
        this.properties = properties;
    }

    /**
     * Download images from URLs and upload to MinIO.
     *
     * @param imageUrls List of image URLs
     * @param entryGuid Feed entry GUID (for MinIO path)
     * @return List of MinIO paths
     */
    public List<String> downloadImages(List<String> imageUrls, String entryGuid) {
        List<String> mediaPaths = new ArrayList<>();

        for (String imageUrl : imageUrls) {
            try {
                String minioPath = downloadAndUpload(imageUrl, entryGuid);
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
     * @param entryGuid Entry GUID
     * @return MinIO path
     */
    private String downloadAndUpload(String imageUrl, String entryGuid) throws Exception {
        log.debug("Downloading image: {}", imageUrl);

        // Download image via HTTP
        byte[] imageData = downloadImage(imageUrl);

        if (imageData == null || imageData.length == 0) {
            throw new RuntimeException("Downloaded image is empty");
        }

        // Generate MinIO path
        String extension = getFileExtension(imageUrl);
        String urlHash = generateUrlHash(imageUrl);

        // Sanitize entry GUID for use in path (remove special chars)
        String sanitizedGuid = entryGuid.replaceAll("[^a-zA-Z0-9-]", "_");
        if (sanitizedGuid.length() > 50) {
            sanitizedGuid = sanitizedGuid.substring(0, 50);
        }

        String minioPath = String.format(
                "rss/%s/image_%s%s",
                sanitizedGuid, urlHash, extension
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
     */
    private byte[] downloadImage(String imageUrl) throws Exception {
        URL url = new URL(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", properties.getClient().getUserAgent());
        connection.setConnectTimeout(properties.getClient().getConnectionTimeout());
        connection.setReadTimeout(properties.getClient().getTimeout());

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
     * Example: "https://example.com/images/photo.jpg" → ".jpg"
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
