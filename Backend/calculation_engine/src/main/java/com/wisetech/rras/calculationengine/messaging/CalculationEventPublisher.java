package com.wisetech.rras.calculationengine.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class CalculationEventPublisher {
    public CalculationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }


    private static final Logger log = LoggerFactory.getLogger(CalculationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.calculation:calculation.exchange}")
    private String exchange;

    public void publishSnapshotCreated(int snapshotId, LocalDate snapshotDate) {
        publish("snapshot.created", event("SNAPSHOT_CREATED", snapshotId, snapshotDate, null, null));
    }

    public void publishSnapshotValidated(int snapshotId) {
        publish("snapshot.validated", event("SNAPSHOT_VALIDATED", snapshotId, null, null, null));
    }

    public void publishCalculationCompleted(int snapshotId, String calculationType) {
        publish("calculation." + calculationType.toLowerCase(), event("CALCULATION_COMPLETED", snapshotId, null, calculationType, null));
    }

    public void publishSnapshotCompleted(int snapshotId) {
        Map<String, Object> e = event("SNAPSHOT_COMPLETED", snapshotId, null, null, null);
        publish("snapshot.completed", e);
        publish("notification.snapshot.completed", e);
    }

    public void publishCalculationFailed(int snapshotId, String calculationType, String error) {
        publish("notification.calculation.failed", event("CALCULATION_FAILED", snapshotId, null, calculationType, error));
    }

    private Map<String, Object> event(String type, int snapshotId, LocalDate snapshotDate, String calculationType, String error) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", type);
        event.put("snapshotId", snapshotId);
        if (snapshotDate != null) event.put("snapshotDate", snapshotDate.toString());
        if (calculationType != null) event.put("calculationType", calculationType);
        if (error != null) event.put("error", error);
        event.put("timestamp", ZonedDateTime.now().toString());
        return event;
    }

    private void publish(String routingKey, Map<String, Object> event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Published {} -> {}", routingKey, event.get("eventType"));
        } catch (Exception e) {
            // Messaging is best-effort; calculations must not fail when RabbitMQ is unavailable.
            log.warn("RabbitMQ publish skipped ({}): {}", routingKey, e.getMessage());
        }
    }
}
