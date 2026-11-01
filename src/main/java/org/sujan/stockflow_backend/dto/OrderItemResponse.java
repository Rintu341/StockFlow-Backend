package org.sujan.stockflow_backend.dto;

import org.sujan.stockflow_backend.entity.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
    public static OrderItemResponse from(OrderItem item) {
        BigDecimal unit = unitPriceOf(item);
        return new OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                unit,
                unit.multiply(BigDecimal.valueOf(item.getQuantity())));
    }

    /** The price saved on the order line; falls back to the product's price for very old rows. */
    public static BigDecimal unitPriceOf(OrderItem item) {
        return item.getUnitPrice() != null ? item.getUnitPrice() : item.getProduct().getPrice();
    }
}
