package com.elmakaoui.notificationservice.events;

import com.elmakaoui.notificationservice.services.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka delivers "at least once": after a crash or a rebalance the same event can come again.
 * The eventId makes the processing idempotent: an event already stored is ignored.
 */
@Component
@Slf4j
public class CreditEventListener {
    private final NotificationService notificationService;

    public CreditEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${credit.kafka.topic}")
    public void onCreditEvent(ConsumerRecord<String, CreditEvent> record) {
        CreditEvent event = record.value();
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            log.warn("Skipped a message without eventId (partition {} offset {})", record.partition(), record.offset());
            return;
        }
        try {
            notificationService.handle(event).ifPresent(n ->
                    log.info("Notification {} created for customer {} from event {} (partition {} offset {})",
                            n.getId(), n.getCustomerId(), event.eventId(), record.partition(), record.offset()));
        } catch (DataIntegrityViolationException ex) {
            // two deliveries of the same event at the same time: the unique eventId column refused the second one
            log.info("Duplicate event {} ignored (unique constraint)", event.eventId());
        }
    }
}
