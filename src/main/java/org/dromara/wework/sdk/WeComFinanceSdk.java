package org.dromara.wework.sdk;

import com.tencent.wework.Finance;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.Map;

@Component
public class WeComFinanceSdk {

    private static final Logger log = LoggerFactory.getLogger(WeComFinanceSdk.class);

    private static final Map<Integer, String> ERROR_CODES = Map.ofEntries(
            Map.entry(10000, "Invalid parameters"),
            Map.entry(10001, "Network error"),
            Map.entry(10002, "Data parsing failed"),
            Map.entry(10003, "System error"),
            Map.entry(10004, "RSA key decryption failed"),
            Map.entry(10005, "Invalid file ID"),
            Map.entry(10006, "Decryption failed"),
            Map.entry(10007, "Can't find the message summary version private key"),
            Map.entry(10008, "Invalid encrypt_key"),
            Map.entry(10009, "Invalid IP"),
            Map.entry(10010, "Data expired")
    );

    private volatile long sdk;

    @Value("${wecom.corp-id}")
    private String corpId;

    @Value("${wecom.secret}")
    private String secret;

    @Value("${wecom.proxy:}")
    private String proxy;

    @Value("${wecom.proxy-password:}")
    private String proxyPassword;

    @Value("${wecom.sync.timeout-seconds:300}")
    private long timeoutSeconds;

    @PostConstruct
    public void init() {
        String nativeLibPath = System.mapLibraryName("WeWorkFinanceSdk_Java");
        log.info("Initializing WeCom Finance SDK, native library: {}", nativeLibPath);

        sdk = Finance.NewSdk();
        if (sdk == 0) {
            throw new WeComSdkException(-1, "Failed to allocate SDK handle (NewSdk returned 0)");
        }

        int ret = Finance.Init(sdk, corpId, secret);
        if (ret != 0) {
            Finance.DestroySdk(sdk);
            sdk = 0;
            throw new WeComSdkException(ret, "SDK Init failed: " + errorMessage(ret));
        }

        log.info("WeCom Finance SDK initialized successfully (handle={})", sdk);
    }

    public String getChatData(long seq, long limit) {
        assertInitialized();
        long timeout = timeoutSeconds;

        try (NativeResourceCleaner.Slice chatData = NativeResourceCleaner.slice()) {
            int ret = Finance.GetChatData(sdk, seq, limit, proxy, proxyPassword, timeout, chatData.pointer());
            if (ret != 0) {
                throw new WeComSdkException(ret, "GetChatData failed: " + errorMessage(ret));
            }
            return chatData.content();
        }
    }

    public byte[] getMediaData(String indexBuf, String sdkFileId) {
        assertInitialized();
        long timeout = timeoutSeconds;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        String currentIndex = indexBuf == null ? "" : indexBuf;

        do {
            try (NativeResourceCleaner.MediaDataWrapper mediaData = NativeResourceCleaner.mediaData()) {
                int ret = Finance.GetMediaData(sdk, currentIndex, sdkFileId, proxy, proxyPassword, timeout, mediaData.pointer());
                if (ret != 0) {
                    throw new WeComSdkException(ret, "GetMediaData failed: " + errorMessage(ret));
                }

                byte[] chunk = mediaData.data();
                if (chunk != null && chunk.length > 0) {
                    buffer.write(chunk, 0, chunk.length);
                }

                if (mediaData.isFinished()) {
                    break;
                }

                currentIndex = mediaData.outIndexBuf();
            }
        } while (true);

        return buffer.toByteArray();
    }

    public String decryptData(String encryptKey, String encryptChatMsg) {
        assertInitialized();

        try (NativeResourceCleaner.Slice msg = NativeResourceCleaner.slice()) {
            int ret = Finance.DecryptData(sdk, encryptKey, encryptChatMsg, msg.pointer());
            if (ret != 0) {
                throw new WeComSdkException(ret, "DecryptData failed: " + errorMessage(ret));
            }
            return msg.content();
        }
    }

    @PreDestroy
    public void destroy() {
        if (sdk != 0) {
            log.info("Destroying WeCom Finance SDK (handle={})", sdk);
            Finance.DestroySdk(sdk);
            sdk = 0;
        }
    }

    private void assertInitialized() {
        if (sdk == 0) {
            throw new WeComSdkException(-1, "SDK is not initialized or has been destroyed");
        }
    }

    private String errorMessage(int errorCode) {
        return ERROR_CODES.getOrDefault(errorCode, "Unknown error (code=" + errorCode + ")");
    }
}