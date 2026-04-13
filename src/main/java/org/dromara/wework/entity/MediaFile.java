package org.dromara.wework.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "media_files")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MediaFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "msgid", nullable = false, length = 128)
    private String msgId;

    @Column(name = "sdkfileid", nullable = false, unique = true, length = 512)
    private String sdkFileId;

    @Column(name = "filename", length = 512)
    private String filename;

    @Column(name = "filesize")
    private Long fileSize;

    @Column(name = "content_type", length = 128)
    private String contentType;

    @Column(name = "md5_hash", length = 64)
    private String md5Hash;

    @Column(name = "storage_path", length = 1024)
    private String storagePath;

    @Column(name = "storage_bucket", length = 256)
    private String storageBucket;

    @Column(name = "download_status", nullable = false, length = 32)
    private String downloadStatus = "PENDING";

    @Column(name = "download_attempts", nullable = false)
    private Integer downloadAttempts = 0;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "downloaded_at")
    private Instant downloadedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}