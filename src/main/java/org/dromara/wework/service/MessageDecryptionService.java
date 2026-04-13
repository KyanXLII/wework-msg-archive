package org.dromara.wework.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.wework.crypto.RsaDecryptionService;
import org.dromara.wework.entity.WeComMessage;
import org.dromara.wework.model.WeComChatMessage;
import org.dromara.wework.sdk.WeComFinanceSdk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class MessageDecryptionService {

    private static final Logger log = LoggerFactory.getLogger(MessageDecryptionService.class);

    private final RsaDecryptionService rsaDecryptionService;
    private final WeComFinanceSdk weComFinanceSdk;
    private final ObjectMapper objectMapper;

    public MessageDecryptionService(RsaDecryptionService rsaDecryptionService,
                                    WeComFinanceSdk weComFinanceSdk,
                                    ObjectMapper objectMapper) {
        this.rsaDecryptionService = rsaDecryptionService;
        this.weComFinanceSdk = weComFinanceSdk;
        this.objectMapper = objectMapper;
    }

    /**
     * Decrypts a WeCom chat message using the provided encryption parameters.
     *
     * @param encryptRandomKey the encrypted random key from the chat data
     * @param encryptChatMsg   the encrypted chat message content
     * @param publicKeyVer     the public key version
     * @return DecryptedMessageResult containing the parsed message and raw JSON
     */
    public DecryptedMessageResult decryptMessage(String encryptRandomKey, String encryptChatMsg, int publicKeyVer) {
        log.debug("Decrypting message: publicKeyVer={}", publicKeyVer);

        String encryptKey = rsaDecryptionService.decryptEncryptRandomKey(encryptRandomKey);
        log.debug("Encrypt key decrypted successfully");

        String decryptedJson = weComFinanceSdk.decryptData(encryptKey, encryptChatMsg);
        log.debug("Chat message decrypted successfully, length={}", decryptedJson.length());

        WeComChatMessage chatMessage;
        try {
            chatMessage = objectMapper.readValue(decryptedJson, WeComChatMessage.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse decrypted message JSON: " + e.getMessage(), e);
        }

        log.info("Message decrypted: msgId={}, msgType={}", chatMessage.getMsgId(), chatMessage.getMsgType());
        return new DecryptedMessageResult(chatMessage, decryptedJson);
    }

    /**
     * Converts a WeComChatMessage to a WeComMessage entity for persistence.
     *
     * @param chatMsg          the decrypted chat message model
     * @param encryptRandomKey the original encrypt_random_key
     * @param encryptChatMsg   the original encrypt_chat_msg
     * @param publicKeyVer     the public key version
     * @return a WeComMessage entity ready for persistence
     */
    public WeComMessage toEntity(WeComChatMessage chatMsg, String encryptRandomKey,
                                  String encryptChatMsg, int publicKeyVer, long seq) {
        return WeComMessage.builder()
                .msgId(chatMsg.getMsgId())
                .msgType(chatMsg.getMsgType())
                .action(chatMsg.getAction())
                .fromUser(chatMsg.getFrom())
                .toList(chatMsg.getToList())
                .roomId(chatMsg.getRoomId())
                .msgTime(chatMsg.getMsgTime())
                .seq(seq)
                .content(chatMsg.getTypeSpecificContent())
                .encryptRandomKey(encryptRandomKey)
                .encryptChatMsg(encryptChatMsg)
                .publicKeyVer(publicKeyVer)
                .build();
    }

    /**
     * Result container for decrypted message data.
     */
    public static class DecryptedMessageResult {
        private final WeComChatMessage message;
        private final String rawJson;

        public DecryptedMessageResult(WeComChatMessage message, String rawJson) {
            this.message = message;
            this.rawJson = rawJson;
        }

        public WeComChatMessage getMessage() {
            return message;
        }

        public String getRawJson() {
            return rawJson;
        }
    }
}