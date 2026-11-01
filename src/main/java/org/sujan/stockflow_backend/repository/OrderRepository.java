package org.sujan.stockflow_backend.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.sujan.stockflow_backend.dto.RecentOrderDto;
import org.sujan.stockflow_backend.entity.Order;
import org.sujan.stockflow_backend.entity.OrderStatus;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByTenantId(Long tenantId);

    long countByTenantIdAndStatus(Long tenantId, OrderStatus status);

    // Two separate methods (not "status is null or ...") because a null enum parameter
    // makes PostgreSQL fail with "could not determine data type of parameter".
    Page<Order> findByTenantId(Long tenantId, Pageable pageable);

    Page<Order> findByTenantIdAndStatus(Long tenantId, OrderStatus status, Pageable pageable);

    Optional<Order> findByIdAndTenantId(Long id, Long tenantId);

    // SELECT ... FOR UPDATE: a second request for the same order waits until the first
    // finishes, then sees the new status. This stops "approve twice" from deducting stock twice.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from org.sujan.stockflow_backend.entity.Order o where o.id = :id and o.tenantId = :tenantId")
    Optional<Order> findByIdAndTenantIdForUpdate(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @Query("""
            select new org.sujan.stockflow_backend.dto.RecentOrderDto(
                o.id, o.customerName, size(o.items), o.createdAt, o.status)
            from org.sujan.stockflow_backend.entity.Order o
            where o.tenantId = :tenantId
            order by o.createdAt desc, o.id desc
            """)
    List<RecentOrderDto> findRecent(@Param("tenantId") Long tenantId, Pageable pageable);
}
