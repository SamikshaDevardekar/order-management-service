package order.management.service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import order.management.service.dto.CreateOrderRequest;
import order.management.service.dto.OrderResponse;
import order.management.service.entity.Order;
import order.management.service.entity.OrderStatus;
import order.management.service.event.OrderEvent;
import order.management.service.exception.InvalidOrderStateException;
import order.management.service.exception.OrderNotFoundException;
import order.management.service.mapper.OrderMapper;
import order.management.service.repository.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = orderMapper.toEntity(request);
        Order savedOrder = orderRepository.save(order);
        eventPublisher.publishEvent(OrderEvent.created(savedOrder));
        log.info("Order created: id={}, customer={}, product={}, total={}",
                savedOrder.getId(), savedOrder.getCustomerEmail(),
                savedOrder.getProductName(), savedOrder.getTotalAmount());
        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID id) {
        Order order = findOrderOrThrow(id);
        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(OrderStatus status) {
        List<Order> orders = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status)
                : orderRepository.findAllByOrderByCreatedAtDesc();

        return orders.stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(UUID id, OrderStatus newStatus) {
        Order order = findOrderOrThrow(id);
        OrderStatus currentStatus = order.getStatus();

        if (!currentStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStateException(
                    String.format("Cannot transition order %s from %s to %s", id, currentStatus, newStatus)
            );
        }

        order.setStatus(newStatus);
        Order updatedOrder = orderRepository.save(order);
        eventPublisher.publishEvent(OrderEvent.statusChanged(updatedOrder, currentStatus));
        log.info("Order status updated: id={}, {} -> {}", updatedOrder.getId(), currentStatus, newStatus);
        return orderMapper.toResponse(updatedOrder);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(UUID id) {
        return updateOrderStatus(id, OrderStatus.CANCELLED);
    }

    private Order findOrderOrThrow(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
