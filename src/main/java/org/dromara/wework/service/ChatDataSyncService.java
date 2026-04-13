package org.dromara.wework.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.wework.crypto.WecomConfig;
import org.dromara.wework.entity.MediaFile;
import org.dromara.wework.entity.SyncCheckpoint;
import org.dromara.wework.entity.WeComMessage;
import org.dromara.wework.model.WeComChatMessage;
import org.dromara.wework.repository.MediaFileRepository;
import org.dromara.wework.repository.SyncCheckpointRepository;
import org.dromara.wework.repository.WeComMessageRepository;
import org.dromara.wework.sdk.WeComFinanceSdk;
import org.dromara.wework.sdk.WeComSdkException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Service
public class ChatDataSyncService {

    private static final Logger log = LoggerFactory.getLogger(ChatDataSyncService.class);

    private static final String CHECKPOINT_NAME = "wecom_message_sync";

    private static final Set<String> MEDIA_TYPES = Set.of(
            "image", "voice", "video", "file", "emotion"
    );

    private final WeComFinanceSdk weComFinanceSdk;
    private final MessageDecryptionService messageDecryptionService;
    private final WecomConfig wecomConfig;
    private final WeComMessageRepository weComMessageRepository;
    private final SyncCheckpointRepository syncCheckpointRepository;
    private final MediaFileRepository mediaFileRepository;
    private final ObjectMapper objectMapper;

    public ChatDataSyncService(WeComFinanceSdk weComFinanceSdk,
                                MessageDecryptionService messageDecryptionService,
                                WecomConfig wecomConfig,
                                WeComMessageRepository weComMessageRepository,
                                SyncCheckpointRepository syncCheckpointRepository,
                                MediaFileRepository mediaFileRepository,
                                ObjectMapper objectMapper) {
        this.weComFinanceSdk = weComFinanceSdk;
        this.messageDecryptionService = messageDecryptionService;
        this.wecomConfig = wecomConfig;
        this.weComMessageRepository = weComMessageRepository;
        this.syncCheckpointRepository = syncCheckpointRepository;
        this.mediaFileRepository = mediaFileRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void syncMessages() {
        SyncCheckpoint checkpoint = getOrCreateCheckpoint();
        checkpoint.setStatus("RUNNING");
        checkpoint.setErrorMessage(null);
        syncCheckpointRepository.save(checkpoint);

        long seq = checkpoint.getLastSeq();
        int batchSize = wecomConfig.getSync().getBatchSize();
        long maxSeq = seq;
        int totalProcessed = 0;

        log.info("Starting chat data sync from seq={}, batchSize={}", seq, batchSize);

        try {
            while (true) {
                log.debug("Fetching chat data: seq={}, limit={}", seq, batchSize);
                String responseJson = weComFinanceSdk.getChatData(seq, batchSize);

                JsonNode root = objectMapper.readTree(responseJson);
                JsonNode chatDataArray = root.get("chatdata");

                if (chatDataArray == null || !chatDataArray.isArray() || chatDataArray.isEmpty()) {
                    log.info("No more chat data available, sync complete");
                    break;
                }

                int batchCount = chatDataArray.size();
                log.info("Received {} messages in batch", batchCount);

                for (JsonNode item : chatDataArray) {
                    String encryptRandomKey = item.get("encrypt_random_key").asText();
                    String encryptChatMsg = item.get("encrypt_chat_msg").asText();
                    int publicKeyVer = item.get("publickey_ver").asInt();
                    long itemSeq = item.get("seq").asLong();

                    try {
                        MessageDecryptionService.DecryptedMessageResult result =
                                messageDecryptionService.decryptMessage(encryptRandomKey, encryptChatMsg, publicKeyVer);

                        WeComMessage entity = messageDecryptionService.toEntity(
                                result.getMessage(), encryptRandomKey, encryptChatMsg, publicKeyVer, itemSeq);

                        if (weComMessageRepository.existsByMsgId(entity.getMsgId())) {
                            log.debug("Message already exists, skipping: msgId={}", entity.getMsgId());
                        } else {
                            weComMessageRepository.save(entity);
                            totalProcessed++;

                            if (isMediaType(result.getMessage().getMsgType())) {
                                createMediaFileEntry(result.getMessage(), itemSeq);
                            }

                            log.debug("Saved message: msgId={}, type={}", entity.getMsgId(), entity.getMsgType());
                        }
                    } catch (WeComSdkException e) {
                        if (e.getErrorCode() == 10001) {
                            log.warn("Network error during decryption, will retry on next sync cycle: {}", e.getMessage());
                            continue;
                        }
                        log.error("SDK error decrypting message at seq={}: {}", itemSeq, e.getMessage());
                        throw e;
                    } catch (Exception e) {
                        log.error("Failed to process message at seq={}: {}", itemSeq, e.getMessage(), e);
                        throw new RuntimeException("Failed to process message at seq=" + itemSeq, e);
                    }

                    if (itemSeq > maxSeq) {
                        maxSeq = itemSeq;
                    }
                }

                seq = maxSeq;
            }

            checkpoint.setLastSeq(maxSeq);
            checkpoint.setLastSyncTime(Instant.now());
            checkpoint.setStatus("IDLE");
            checkpoint.setRecordsProcessed(
                    (checkpoint.getRecordsProcessed() != null ? checkpoint.getRecordsProcessed() : 0) + totalProcessed);
            syncCheckpointRepository.save(checkpoint);
            log.info("Chat data sync completed: processed={} messages, lastSeq={}", totalProcessed, maxSeq);

        } catch (WeComSdkException e) {
            if (e.getErrorCode() == 10001) {
                log.warn("Network error during sync, marking checkpoint for retry: {}", e.getMessage());
                checkpoint.setStatus("IDLE");
                checkpoint.setErrorMessage("Network error: " + e.getMessage());
                checkpoint.setLastSyncTime(Instant.now());
                syncCheckpointRepository.save(checkpoint);
                return;
            }
            log.error("SDK error during sync: {}", e.getMessage());
            checkpoint.setStatus("FAILED");
            checkpoint.setErrorMessage(e.getMessage());
            checkpoint.setLastSyncTime(Instant.now());
            syncCheckpointRepository.save(checkpoint);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error during sync: {}", e.getMessage(), e);
            checkpoint.setStatus("FAILED");
            checkpoint.setErrorMessage(e.getMessage());
            checkpoint.setLastSyncTime(Instant.now());
            syncCheckpointRepository.save(checkpoint);
            throw new RuntimeException("Sync failed", e);
        }
    }

    private SyncCheckpoint getOrCreateCheckpoint() {
        return syncCheckpointRepository.findByName(CHECKPOINT_NAME)
                .orElseGet(() -> {
                    SyncCheckpoint cp = SyncCheckpoint.builder()
                            .name(CHECKPOINT_NAME)
                            .lastSeq(0L)
                            .status("IDLE")
                            .recordsProcessed(0)
                            .build();
                    return syncCheckpointRepository.save(cp);
                });
    }

    private boolean isMediaType(String msgType) {
        return msgType != null && MEDIA_TYPES.contains(msgType);
    }

    private void createMediaFileEntry(WeComChatMessage chatMsg, long seq) {
        String sdkFileId = extractSdkFileId(chatMsg);
        if (sdkFileId == null || sdkFileId.isEmpty()) {
            log.warn("Media message has no sdkfileid: msgId={}, type={}", chatMsg.getMsgId(), chatMsg.getMsgType());
            return;
        }

        if (mediaFileRepository.findBySdkFileId(sdkFileId).isPresent()) {
            log.debug("Media file already registered: sdkFileId={}", sdkFileId);
            return;
        }

        String filename = extractFilename(chatMsg);
        Long fileSize = extractFileSize(chatMsg);

        MediaFile mediaFile = MediaFile.builder()
                .msgId(chatMsg.getMsgId())
                .sdkFileId(sdkFileId)
                .filename(filename)
                .fileSize(fileSize)
                .contentType(resolveContentType(chatMsg.getMsgType()))
                .downloadStatus("PENDING")
                .downloadAttempts(0)
                .build();

        mediaFileRepository.save(mediaFile);
        log.info("Created media file entry: msgId={}, sdkFileId={}, type={}",
                chatMsg.getMsgId(), sdkFileId, chatMsg.getMsgType());
    }

    private String extractSdkFileId(WeComChatMessage chatMsg) {
        Map<String, Object> content = chatMsg.getTypeSpecificContent();
        Object sdkFileId = content.get("sdkfileid");
        return sdkFileId != null ? sdkFileId.toString() : null;
    }

    private String extractFilename(WeComChatMessage chatMsg) {
        Map<String, Object> content = chatMsg.getTypeSpecificContent();
        Object filename = content.get("filename");
        if (filename != null) {
            return filename.toString();
        }
        return chatMsg.getMsgType() + "_" + chatMsg.getMsgId();
    }

    private Long extractFileSize(WeComChatMessage chatMsg) {
        Map<String, Object> content = chatMsg.getTypeSpecificContent();
        Object filesize = content.get("filesize");
        if (filesize instanceof Number) {
            return ((Number) filesize).longValue();
        }
        return null;
    }

    private String resolveContentType(String msgType) {
        return switch (msgType) {
            case "image" -> "image/jpeg";
            case "voice" -> "audio/amr";
            case "video" -> "video/mp4";
            case "file" -> "application/octet-stream";
            case "emotion" -> "image/gif";
            default -> "application/octet-stream";
        };
    }

    public int determineMediaType(String msgType) {
        return isMediaType(msgType) ? 1 : 0;
    }
}