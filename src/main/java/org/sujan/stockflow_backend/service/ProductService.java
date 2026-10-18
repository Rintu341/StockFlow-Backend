package org.sujan.stockflow_backend.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;   // Spring's, NOT jakarta.transaction
import org.sujan.stockflow_backend.dto.PageResponse;
import org.sujan.stockflow_backend.dto.ProductRequest;
import org.sujan.stockflow_backend.dto.ProductResponse;
import org.sujan.stockflow_backend.entity.Product;
import org.sujan.stockflow_backend.exception.ProductInUseException;
import org.sujan.stockflow_backend.exception.ProductNotFoundException;
import org.sujan.stockflow_backend.repository.ProductRepository;
import org.sujan.stockflow_backend.security.UserPrincipal;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    private Long getCurrentTenantId() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return principal.getTenantId();
    }

    private Product findOwned(Long id) {
        return productRepository.findByIdAndTenantId(id, getCurrentTenantId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(String search, int page, int size) {
        Long tenantId = getCurrentTenantId();

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id")));

        String term = search == null ? "" : search.trim();
        Page<Product> result = term.isEmpty()
                ? productRepository.findByTenantId(tenantId, pageable)
                : productRepository.search(tenantId, term, pageable);

        return PageResponse.from(result, ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductResponse.from(findOwned(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product(
                request.name().trim(),
                request.category().trim(),
                request.price(),
                request.stockQuantity());
        product.setTenantId(getCurrentTenantId());   // from the token, never from the client
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findOwned(id);
        product.setName(request.name().trim());
        product.setCategory(request.category().trim());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findOwned(id);
        if (productRepository.countOrderItemsByProductId(id) > 0) {
            throw new ProductInUseException(
                    "This product is part of existing orders and can't be deleted.");
        }
        productRepository.delete(product);
    }
}
