package org.dromara.wework.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.wework.crypto.WecomConfig;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

@Slf4j
@Configuration
@EnableConfigurationProperties({StorageProperties.class, WecomConfig.class})
@RequiredArgsConstructor
public class StorageConfig {

    private final StorageProperties storageProperties;

    @Bean
    public S3Client s3Client() {
        StorageProperties.S3Properties s3 = storageProperties.getS3();

        S3Configuration.Builder s3ConfigBuilder = S3Configuration.builder();
        if (s3.isPathStyleAccess()) {
            s3ConfigBuilder.pathStyleAccessEnabled(true);
        }

        return S3Client.builder()
                .endpointOverride(URI.create(s3.getEndpoint()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey())))
                .region(Region.of(s3.getRegion()))
                .serviceConfiguration(s3ConfigBuilder.build())
                .build();
    }

    @Bean
    public S3Presigner s3Presigner() {
        StorageProperties.S3Properties s3 = storageProperties.getS3();

        S3Configuration.Builder s3ConfigBuilder = S3Configuration.builder();
        if (s3.isPathStyleAccess()) {
            s3ConfigBuilder.pathStyleAccessEnabled(true);
        }

        return S3Presigner.builder()
                .endpointOverride(URI.create(s3.getEndpoint()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey())))
                .region(Region.of(s3.getRegion()))
                .serviceConfiguration(s3ConfigBuilder.build())
                .build();
    }

    @PostConstruct
    public void createBucketIfNotExists() {
        StorageProperties.S3Properties s3 = storageProperties.getS3();
        String bucket = s3.getBucket();

        try {
            s3Client().headBucket(HeadBucketRequest.builder()
                    .bucket(bucket)
                    .build());
            log.info("S3 bucket '{}' already exists", bucket);
        } catch (NoSuchBucketException e) {
            log.info("S3 bucket '{}' does not exist, creating...", bucket);
            s3Client().createBucket(CreateBucketRequest.builder()
                    .bucket(bucket)
                    .build());
            log.info("S3 bucket '{}' created successfully", bucket);
        } catch (Exception e) {
            log.warn("Failed to check/create S3 bucket '{}': {}", bucket, e.getMessage());
        }
    }
}
