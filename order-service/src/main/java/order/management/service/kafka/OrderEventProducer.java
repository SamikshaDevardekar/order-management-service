package order.management.service.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import order.management.service.event.OrderEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    public void sendOrderEvent(OrderEvent event) {
        // Using orderId as the Kafka message key ensures all events for the same
        // order land in the same partition, preserving their chronological order.
        String messageKey = event.orderId().toString();

        kafkaTemplate.send(orderEventsTopic, messageKey, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish event to Kafka: eventId={}, eventType={}, key={}",
                                event.eventId(), event.eventType(), messageKey, ex);
                        return;
                    }

                    RecordMetadata metadata = result.getRecordMetadata();
                    log.info("Published Kafka event: topic={}, partition={}, offset={}, key={}, eventType={}, eventId={}",
                            metadata.topic(),
                            metadata.partition(),
                            metadata.offset(),
                            messageKey,
                            event.eventType(),
                            event.eventId());
                });
    }
}
