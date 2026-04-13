package org.dromara.wework.service;

import org.dromara.wework.config.StorageProperties;
import org.dromara.wework.entity.MediaFile;
import org.dromara.wework.repository.MediaFileRepository;
import org.dromara.wework.sdk.WeComFinanceSdk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class MediaDownloadService {

    private static final Logger log = LoggerFactory.getLogger(MediaDownloadService.class);

    private static final int MAX_DOWNLOAD_ATTEMPTS = 3;

    private final WeComFinanceSdk weComFinanceSdk;
    private final S3Client s3Client;
    private final MediaFileRepository mediaFileRepository;
    private final StorageProperties storageProperties;

    public MediaDownloadService(WeComFinanceSdk weComFinanceSdk,
                                S3Client s3Client,
                                MediaFileRepository mediaFileRepository,
                                StorageProperties storageProperties) {
        this.weComFinanceSdk = weComFinanceSdk;
        this.s3Client = s3Client;
        this.mediaFileRepository = mediaFileRepository;
        this.storageProperties = storageProperties;
    }

    public void downloadMedia(MediaFile mediaFile) {
        log.info("Downloading media: sdkFileId={}, msgId={}", mediaFile.getSdkFileId(), mediaFile.getMsgId());

        mediaFile.setDownloadStatus("DOWNLOADING");
        mediaFileRepository.save(mediaFile);

        try {
            byte[] data = weComFinanceSdk.getMediaData("", mediaFile.getSdkFileId());
            log.info("Downloaded media data: sdkFileId={}, size={} bytes", mediaFile.getSdkFileId(), data.length);

            String storagePath = buildStoragePath(mediaFile);
            String bucket = storageProperties.getS3().getBucket();
            String contentType = mediaFile.getContentType() != null
                    ? mediaFile.getContentType() : "application/octet-stream";

            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(storagePath)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromBytes(data));

            mediaFile.setStoragePath(storagePath);
            mediaFile.setStorageBucket(bucket);
            mediaFile.setDownloadStatus("COMPLETED");
            mediaFile.setDownloadedAt(Instant.now());
            mediaFileRepository.save(mediaFile);

            log.info("Media uploaded to S3: bucket={}, key={}", bucket, storagePath);
        } catch (Exception e) {
            int attempts = mediaFile.getDownloadAttempts() + 1;
            mediaFile.setDownloadAttempts(attempts);
            mediaFile.setErrorMessage(e.getMessage());

            if (attempts >= MAX_DOWNLOAD_ATTEMPTS) {
                mediaFile.setDownloadStatus("FAILED");
                log.error("Media download failed after {} attempts: sdkFileId={}, error={}",
                        attempts, mediaFile.getSdkFileId(), e.getMessage());
            } else {
                mediaFile.setDownloadStatus("PENDING");
                log.warn("Media download failed (attempt {}/{}): sdkFileId={}, error={}",
                        attempts, MAX_DOWNLOAD_ATTEMPTS, mediaFile.getSdkFileId(), e.getMessage());
            }

            mediaFileRepository.save(mediaFile);
        }
    }

    public void processPendingDownloads() {
        List<MediaFile> pendingFiles = mediaFileRepository.findByDownloadStatus("PENDING");
        List<MediaFile> retryableFiles = mediaFileRepository.findByDownloadStatusAndDownloadAttemptsLessThan("FAILED", MAX_DOWNLOAD_ATTEMPTS);

        pendingFiles.addAll(retryableFiles);

        if (pendingFiles.isEmpty()) {
            log.debug("No pending media downloads");
            return;
        }

        log.info("Processing {} pending media downloads", pendingFiles.size());

        for (MediaFile mediaFile : pendingFiles) {
            try {
                downloadMedia(mediaFile);
            } catch (Exception e) {
                log.error("Unexpected error downloading media sdkFileId={}: {}",
                        mediaFile.getSdkFileId(), e.getMessage(), e);
            }
        }

        log.info("Media download batch completed");
    }

    private String buildStoragePath(MediaFile mediaFile) {
        String msgType = mediaFile.getContentType() != null
                ? extractMediaType(mediaFile.getContentType()) : "unknown";
        String datePath = Instant.ofEpochMilli(
                mediaFile.getCreatedAt() != null ? mediaFile.getCreatedAt().toEpochMilli() : Instant.now().toEpochMilli()
        ).atZone(ZoneId.of("UTC")).format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        return String.format("media/%s/%s/%s", msgType, datePath, mediaFile.getSdkFileId());
    }

    private String extractMediaType(String contentType) {
        if (contentType.startsWith("image/")) return "image";
        if (contentType.startsWith("audio/")) return "voice";
        if (contentType.startsWith("video/")) return "video";
        return "file";
    }
}