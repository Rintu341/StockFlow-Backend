package org.sujan.stockflow_backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.sujan.stockflow_backend.dto.CreateOrderRequest;
import org.sujan.stockflow_backend.dto.OrderResponse;
import org.sujan.stockflow_backend.dto.OrderSummaryResponse;
import org.sujan.stockflow_backend.dto.PageResponse;
import org.sujan.stockflow_backend.entity.OrderStatus;
import org.sujan.stockflow_backend.service.OrderService;

@RestController
@RequestMapping("api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    // GET /api/orders?status=PENDING&page=0&size=20   (status is optional)
    @GetMapping
    public PageResponse<OrderSummaryResponse> getOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return orderService.getOrders(status, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping("/{id}/approve")
    public OrderResponse approveOrder(@PathVariable Long id) {
        return orderService.approveOrder(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PutMapping("/{id}/reject")
    public OrderResponse rejectOrder(@PathVariable Long id) {
        return orderService.rejectOrder(id);
    }

    @PutMapping("/{id}/pack")
    public OrderResponse markPacked(@PathVariable Long id) {
        return orderService.markPacked(id);
    }

    @PutMapping("/{id}/ship")
    public OrderResponse markShipped(@PathVariable Long id) {
        return orderService.markShipped(id);
    }
}
