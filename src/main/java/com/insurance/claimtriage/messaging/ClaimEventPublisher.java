package com.insurance.claimtriage.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClaimEventPublisher {

    private final KafkaTemplate<String, Object> kafka;

    public ClaimEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    /** Keyed by claim id so all events for one claim stay ordered on one partition. */
    public void publish(String topic, ClaimEvent event) {
        kafka.send(topic, event.claimId().toString(), event);
    }
}
