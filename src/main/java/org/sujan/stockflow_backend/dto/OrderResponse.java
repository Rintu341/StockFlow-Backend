package org.sujan.stockflow_backend.dto;

import org.sujan.stockflow_backend.entity.Order;
import org.sujan.stockflow_backend.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Full order, used for the detail screen and as the result of create and status changes. */
public record OrderResponse(
        Long id,
        String customerName,
        OrderStatus status,
        Instant createdAt,
        int itemsCount,
        BigDecimal total,
        List<OrderItemResponse> items
) {
    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();
        BigDecimal total = items.stream()
                .map(OrderItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderResponse(order.getId(), order.getCustomerName(), order.getStatus(),
                order.getCreatedAt(), items.size(), total, items);
    }
}
