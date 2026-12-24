package order.management.service.service;

import order.management.service.dto.CreateOrderRequest;
import order.management.service.dto.OrderResponse;
import order.management.service.entity.OrderStatus;

import java.util.List;
import java.util.UUID;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse getOrderById(UUID id);

    List<OrderResponse> getOrders(OrderStatus status);

    OrderResponse updateOrderStatus(UUID id, OrderStatus newStatus);

    OrderResponse cancelOrder(UUID id);
}
