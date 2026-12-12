package com.elmakaoui.creditservice.events;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class CreditEventPublisher {
    private final KafkaTemplate<String, CreditEvent> kafkaTemplate;
    private final String topic;

    public CreditEventPublisher(KafkaTemplate<String, CreditEvent> kafkaTemplate,
                                @Value("${credit.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        try {
            kafkaTemplate.send(topic, event.reference(), event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish {} {} ({})", event.type(), event.reference(), event.eventId(), ex);
                } else {
                    log.info("Published {} {} ({}) to partition {} offset {}", event.type(), event.reference(),
                            event.eventId(), result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (Exception ex) {
            log.error("Failed to publish {} {} ({})", event.type(), event.reference(), event.eventId(), ex);
        }
    }
}
