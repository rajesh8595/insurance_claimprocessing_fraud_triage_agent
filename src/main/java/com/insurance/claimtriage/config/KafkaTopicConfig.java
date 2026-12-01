package com.insurance.claimtriage.config;

import com.insurance.claimtriage.messaging.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic claimSubmittedTopic() {
        return TopicBuilder.name(Topics.CLAIM_SUBMITTED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic claimReviewRequiredTopic() {
        return TopicBuilder.name(Topics.CLAIM_REVIEW_REQUIRED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic claimDecidedTopic() {
        return TopicBuilder.name(Topics.CLAIM_DECIDED).partitions(3).replicas(1).build();
    }
}
