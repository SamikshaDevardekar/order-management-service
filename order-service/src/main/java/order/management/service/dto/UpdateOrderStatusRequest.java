package order.management.service.dto;

import jakarta.validation.constraints.NotNull;
import order.management.service.entity.OrderStatus;

public record UpdateOrderStatusRequest(
        @NotNull(message = "Status is required")
        OrderStatus status
) {
}
