package com.insurance.claimtriage.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

@Configuration
public class S3Config {

    /** Credentials come from the default AWS provider chain (env vars, profile, instance role). */
    @Bean
    S3Client s3Client(ClaimsProperties properties) {
        ClaimsProperties.Storage storage = properties.storage();
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(storage.region()))
                .forcePathStyle(storage.pathStyleAccess());
        if (storage.endpoint() != null && !storage.endpoint().toString().isBlank()) {
            builder.endpointOverride(storage.endpoint());
        }
        return builder.build();
    }
}
