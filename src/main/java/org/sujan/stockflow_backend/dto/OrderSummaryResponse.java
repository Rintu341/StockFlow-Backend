package org.sujan.stockflow_backend.dto;

import org.sujan.stockflow_backend.entity.Order;
import org.sujan.stockflow_backend.entity.OrderItem;
import org.sujan.stockflow_backend.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** One row of the orders list: no line items, just what the card needs. */
public record OrderSummaryResponse(
        Long id,
        String customerName,
        int itemsCount,
        BigDecimal total,
        Instant createdAt,
        OrderStatus status
) {
    public static OrderSummaryResponse from(Order order) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : order.getItems()) {
            total = total.add(OrderItemResponse.unitPriceOf(item)
                    .multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return new OrderSummaryResponse(order.getId(), order.getCustomerName(),
                order.getItems().size(), total, order.getCreatedAt(), order.getStatus());
    }
}
