package org.sujan.stockflow_backend.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Used for both create and update. It deliberately has NO id and NO tenantId,
 * so a client can never choose which row it overwrites or which tenant owns it.
 */
public record ProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(max = 120, message = "Product name must be at most 120 characters")
        String name,

        @NotBlank(message = "Category is required")
        @Size(max = 60, message = "Category must be at most 60 characters")
        String category,

        @NotNull(message = "Price is required")
        @Positive(message = "Price must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Price can have at most 2 decimal places")
        BigDecimal price,

        @NotNull(message = "Stock quantity is required")
        @PositiveOrZero(message = "Stock quantity can't be negative")
        @Max(value = 100_000_000, message = "Stock quantity is too large")
        Integer stockQuantity
) {
}
