package org.dromara.wework.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {

    private String type = "s3";

    private S3Properties s3 = new S3Properties();

    @Data
    public static class S3Properties {
        private String endpoint = "http://localhost:9000";
        private String region = "us-east-1";
        private String bucket = "wework-media";
        private String accessKey = "minioadmin";
        private String secretKey = "minioadmin";
        private boolean pathStyleAccess = true;
    }
}
