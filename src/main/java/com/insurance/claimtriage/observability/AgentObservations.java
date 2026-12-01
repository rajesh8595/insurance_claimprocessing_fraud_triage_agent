package com.insurance.claimtriage.observability;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Wraps each agent call in a Micrometer Observation, which yields a timer
 * ({@code claim.agent}, tagged by agent) and an OpenTelemetry span per call.
 */
@Component
public class AgentObservations {

    private final ObservationRegistry registry;

    public AgentObservations(ObservationRegistry registry) {
        this.registry = registry;
    }

    public <T> T observe(String agent, String claimId, Supplier<T> call) {
        return Observation.createNotStarted("claim.agent", registry)
                .lowCardinalityKeyValue("agent", agent)
                .highCardinalityKeyValue("claim.id", claimId)
                .observe(call);
    }
}
