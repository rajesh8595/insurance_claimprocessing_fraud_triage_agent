package com.insurance.claimtriage.config;

import java.math.BigDecimal;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claims")
public record ClaimsProperties(Adjudication adjudication, Fraud fraud, Temporal temporal, Storage storage) {

    /**
     * @param autoApproveMaxAmount claims above this always go to an adjuster
     * @param fraudThreshold       fraud score (0-100) at or above which a claim goes to an adjuster
     */
    public record Adjudication(BigDecimal autoApproveMaxAmount, int fraudThreshold) {
    }

    /**
     * @param tariffTolerance   a line item is "inflated" when it exceeds tariff max x this factor
     * @param mismatchTolerance allowed relative gap between the claimed amount and the sum of bills
     */
    public record Fraud(BigDecimal tariffTolerance, BigDecimal mismatchTolerance) {
    }

    public record Temporal(String target, String namespace, String taskQueue) {
    }

    /**
     * @param endpoint optional override for MinIO / LocalStack; leave unset for AWS
     */
    public record Storage(String bucket, String region, URI endpoint, boolean pathStyleAccess) {
    }
}
