package org.sujan.stockflow_backend.dto;

import org.sujan.stockflow_backend.entity.Product;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        int stockQuantity
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getCategory(),
                p.getPrice(), p.getStockQuantity());
    }
}
