package org.dromara.wework.crypto;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "wecom")
public class WecomConfig {

    private String corpId;
    private String secret;
    private String rsaKeyPath;
    private String rsaKeyBase64;
    private String proxy;
    private String proxyPassword;

    private SyncConfig sync = new SyncConfig();

    @Data
    public static class SyncConfig {
        private int batchSize = 500;
        private int timeoutSeconds = 30;
        private String cron = "0 */5 * * * *";
    }
}
