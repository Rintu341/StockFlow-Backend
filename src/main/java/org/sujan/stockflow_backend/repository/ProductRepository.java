package org.sujan.stockflow_backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.sujan.stockflow_backend.entity.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByTenantId(Long tenantId);

    Boolean existsByTenantId(Long tenantId);

    long countByTenantId(Long tenantId);

    Optional<Product> findByIdAndTenantId(Long id, Long tenantId);

    List<Product> findAllByIdInAndTenantId(Collection<Long> ids, Long tenantId);

    Page<Product> findByTenantId(Long tenantId, Pageable pageable);

    @Query("""
            select p from Product p
            where p.tenantId = :tenantId
              and (lower(p.name) like lower(concat('%', :search, '%'))
                or lower(p.category) like lower(concat('%', :search, '%')))
            """)
    Page<Product> search(@Param("tenantId") Long tenantId,
                         @Param("search") String search,
                         Pageable pageable);

    @Query("select count(oi) from OrderItem oi where oi.product.id = :productId")
    long countOrderItemsByProductId(@Param("productId") Long productId);

    @Modifying
    @Query("""
            update Product p set p.stockQuantity = p.stockQuantity - :qty
            where p.id = :id and p.tenantId = :tenantId and p.stockQuantity >= :qty
            """)
    int deductStock(@Param("id") Long id,
                    @Param("tenantId") Long tenantId,
                    @Param("qty") int qty);
}
