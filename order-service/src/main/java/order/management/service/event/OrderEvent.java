package order.management.service.event;

import order.management.service.entity.Order;
import order.management.service.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderEvent(
        UUID eventId,
        OrderEventType eventType,
        UUID orderId,
        String customerName,
        String customerEmail,
        String productName,
        Integer quantity,
        BigDecimal totalAmount,
        OrderStatus previousStatus,
        OrderStatus currentStatus,
        Instant occurredAt
) {
    public static OrderEvent created(Order order) {
        return new OrderEvent(
                UUID.randomUUID(),
                OrderEventType.ORDER_CREATED,
                order.getId(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getProductName(),
                order.getQuantity(),
                order.getTotalAmount(),
                null,
                order.getStatus(),
                Instant.now()
        );
    }

    public static OrderEvent statusChanged(Order order, OrderStatus previousStatus) {
        OrderEventType type = (order.getStatus() == OrderStatus.CANCELLED)
                ? OrderEventType.ORDER_CANCELLED
                : OrderEventType.ORDER_STATUS_UPDATED;

        return new OrderEvent(
                UUID.randomUUID(),
                type,
                order.getId(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getProductName(),
                order.getQuantity(),
                order.getTotalAmount(),
                previousStatus,
                order.getStatus(),
                Instant.now()
        );
    }
}
