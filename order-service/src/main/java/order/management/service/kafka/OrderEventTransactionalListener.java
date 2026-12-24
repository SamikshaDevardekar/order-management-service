package order.management.service.kafka;

import lombok.RequiredArgsConstructor;
import order.management.service.event.OrderEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderEventTransactionalListener {

    private final OrderEventProducer orderEventProducer;

    // Wait until PostgreSQL commits before sending to Kafka so a rolled-back
    // transaction never emits a phantom event for an order that does not exist.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderEvent(OrderEvent event) {
        orderEventProducer.sendOrderEvent(event);
    }
}
