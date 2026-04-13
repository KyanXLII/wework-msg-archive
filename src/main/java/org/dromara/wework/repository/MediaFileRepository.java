package org.dromara.wework.repository;

import org.dromara.wework.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    
    Optional<MediaFile> findBySdkFileId(String sdkFileId);
    
    List<MediaFile> findByDownloadStatus(String downloadStatus);
    
    List<MediaFile> findByDownloadStatusAndDownloadAttemptsLessThan(String status, int maxAttempts);
    
    List<MediaFile> findByMsgId(String msgId);
}