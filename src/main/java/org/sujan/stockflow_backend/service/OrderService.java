package org.sujan.stockflow_backend.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;   // Spring's, NOT jakarta.transaction
import org.sujan.stockflow_backend.dto.CreateOrderRequest;
import org.sujan.stockflow_backend.dto.OrderItemRequest;
import org.sujan.stockflow_backend.dto.OrderResponse;
import org.sujan.stockflow_backend.dto.OrderSummaryResponse;
import org.sujan.stockflow_backend.dto.PageResponse;
import org.sujan.stockflow_backend.entity.Order;
import org.sujan.stockflow_backend.entity.OrderItem;
import org.sujan.stockflow_backend.entity.OrderStatus;
import org.sujan.stockflow_backend.entity.Product;
import org.sujan.stockflow_backend.exception.InvalidOrderStateException;
import org.sujan.stockflow_backend.exception.OrderNotFoundException;
import org.sujan.stockflow_backend.exception.ProductNotFoundException;
import org.sujan.stockflow_backend.repository.OrderRepository;
import org.sujan.stockflow_backend.repository.ProductRepository;
import org.sujan.stockflow_backend.security.UserPrincipal;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final int MAX_PAGE_SIZE = 50;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    private Long getCurrentTenantId() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return principal.getTenantId();
    }

    private Order findOwned(Long id) {
        return orderRepository.findByIdAndTenantId(id, getCurrentTenantId())
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + id));
    }

    // Used by every status change: locks the row so concurrent requests run one after another
    private Order findOwnedForUpdate(Long id) {
        return orderRepository.findByIdAndTenantIdForUpdate(id, getCurrentTenantId())
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + id));
    }

    private void requireStatus(Order order, OrderStatus expected, String message) {
        if (order.getStatus() != expected) {
            throw new InvalidOrderStateException(message);
        }
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Long tenantId = getCurrentTenantId();

        // Same product sent twice? Merge into one line.
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest line : request.getItems()) {
            quantities.merge(line.getProductId(), line.getQuantity(), Integer::sum);
        }

        // One query for all products, restricted to this tenant
        Map<Long, Product> products = productRepository
                .findAllByIdInAndTenantId(quantities.keySet(), tenantId).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        if (products.size() != quantities.size()) {
            throw new ProductNotFoundException("One or more products were not found");
        }

        Order order = new Order(tenantId, request.getCustomerName().trim());
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            int quantity = entry.getValue();

            // Early, friendly check. The real, race-proof check happens again at approval.
            if (product.getStockQuantity() < quantity) {
                throw new InvalidOrderStateException("Not enough stock for " + product.getName()
                        + " (available: " + product.getStockQuantity() + ")");
            }
            // Save the price now, so later price edits don't change this order
            order.getItems().add(new OrderItem(order, product, quantity, product.getPrice()));
        }
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getOrders(OrderStatus status, int page, int size) {
        Long tenantId = getCurrentTenantId();

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));

        Page<Order> result = status == null
                ? orderRepository.findByTenantId(tenantId, pageable)
                : orderRepository.findByTenantIdAndStatus(tenantId, status, pageable);

        return PageResponse.from(result, OrderSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return OrderResponse.from(findOwned(id));
    }

    @Transactional
    public OrderResponse approveOrder(Long id) {
        Order order = findOwnedForUpdate(id);
        requireStatus(order, OrderStatus.PENDING, "Only pending orders can be approved");

        // Lowest product id first, always: two orders never wait on each other in a circle
        List<OrderItem> lines = order.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        for (OrderItem line : lines) {
            int updated = productRepository.deductStock(
                    line.getProduct().getId(), order.getTenantId(), line.getQuantity());
            if (updated == 0) {
                // Throwing rolls back the whole transaction, including stock already deducted
                // for earlier lines, so an order is never half-approved.
                throw new InvalidOrderStateException(
                        "Insufficient stock for product: " + line.getProduct().getName());
            }
        }

        order.setStatus(OrderStatus.APPROVED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse rejectOrder(Long id) {
        Order order = findOwnedForUpdate(id);
        requireStatus(order, OrderStatus.PENDING, "Only pending orders can be rejected");
        order.setStatus(OrderStatus.REJECTED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse markPacked(Long id) {
        Order order = findOwnedForUpdate(id);
        requireStatus(order, OrderStatus.APPROVED, "Only approved orders can be packed");
        order.setStatus(OrderStatus.PACKED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse markShipped(Long id) {
        Order order = findOwnedForUpdate(id);
        requireStatus(order, OrderStatus.PACKED, "Only packed orders can be shipped");
        order.setStatus(OrderStatus.SHIPPED);
        return OrderResponse.from(orderRepository.save(order));
    }
}
