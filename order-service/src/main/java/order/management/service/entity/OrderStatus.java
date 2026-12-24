package order.management.service.entity;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    CREATED,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus next) {
        if (next == null || next == this) {
            return false;
        }
        return switch (this) {
            case CREATED -> EnumSet.of(CONFIRMED, CANCELLED).contains(next);
            case CONFIRMED -> EnumSet.of(SHIPPED, CANCELLED).contains(next);
            case SHIPPED -> Set.of(DELIVERED).contains(next);
            case DELIVERED, CANCELLED -> false;
        };
    }
}
