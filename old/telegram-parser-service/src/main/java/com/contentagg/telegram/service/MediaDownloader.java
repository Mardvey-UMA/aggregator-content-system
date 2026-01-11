package com.contentagg.telegram.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import it.tdlight.client.SimpleTelegramClient;
import it.tdlight.jni.TdApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class MediaDownloader {

    private static final Logger log = LoggerFactory.getLogger(MediaDownloader.class);

    private final SimpleTelegramClient telegramClient;
    private final MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    public MediaDownloader(
            SimpleTelegramClient telegramClient,
            MinioClient minioClient) {
        this.telegramClient = telegramClient;
        this.minioClient = minioClient;
    }

    public List<String> downloadMedia(TdApi.Message message, TdApi.Chat channel) {
        List<String> mediaPaths = new ArrayList<>();

        TdApi.File file = null;
        String fileType = null;

        switch (message.content) {
            case TdApi.MessagePhoto photo -> {
                TdApi.PhotoSize[] sizes = photo.photo.sizes;
                if (sizes.length > 0) {
                    file = sizes[sizes.length - 1].photo;
                    fileType = "photo";
                }
            }
            case TdApi.MessageVideo video -> {
                file = video.video.video;
                fileType = "video";
            }
            case TdApi.MessageDocument doc -> {
                file = doc.document.document;
                fileType = "document";
            }
            case TdApi.MessageAudio audio -> {
                file = audio.audio.audio;
                fileType = "audio";
            }
            default -> {
            }
        }

        if (file != null) {
            try {
                String minioPath = downloadAndUpload(file, fileType, channel.id, message.id);
                mediaPaths.add(minioPath);
            } catch (Exception e) {
                log.error("Failed to download media for message {}", message.id, e);
            }
        }

        return mediaPaths;
    }

    private String downloadAndUpload(
            TdApi.File file,
            String fileType,
            long channelId,
            long messageId) throws Exception {

        log.debug("Downloading {} (file_id: {})", fileType, file.id);

        // Download via TDLib
        TdApi.DownloadFile downloadRequest = new TdApi.DownloadFile(
                file.id, 32, 0, 0, true);

        CompletableFuture<TdApi.File> future = new CompletableFuture<>();

        telegramClient.send(downloadRequest, result -> {
            if (result.isError()) {
                future.completeExceptionally(
                        new RuntimeException(result.getError().message));
            } else {
                future.complete((TdApi.File) result.get());
            }
        });

        TdApi.File downloadedFile = future.join();

        if (!downloadedFile.local.isDownloadingCompleted) {
            throw new RuntimeException("Download not completed for file: " + file.id);
        }

        // Upload to MinIO
        Path localPath = Paths.get(downloadedFile.local.path);
        String extension = getFileExtension(localPath);
        String minioPath = String.format(
                "telegram/%d/%d_%s_%d%s",
                channelId, messageId, fileType, file.id, extension
        );

        try (FileInputStream fis = new FileInputStream(localPath.toFile())) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(minioPath)
                            .stream(fis, Files.size(localPath), -1)
                            .build()
            );
        }

        log.info("Uploaded to MinIO: {}", minioPath);
        return minioPath;
    }

    private String getFileExtension(Path path) {
        String filename = path.getFileName().toString();
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(dotIndex) : "";
    }
}
