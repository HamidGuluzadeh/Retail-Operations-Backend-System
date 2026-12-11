package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.PurchaseOrderEntity;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrderEntity, String> {

    @EntityGraph(attributePaths = {"supplier", "store"})
    Optional<PurchaseOrderEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"supplier", "store"})
    Optional<PurchaseOrderEntity> findWithDetailsByOrderNumber(String orderNumber);

    boolean existsBySupplierIdAndStatusNotIn(String supplierId, List<PurchaseOrderStatus> statuses);

    @EntityGraph(attributePaths = {"supplier", "store"})
    @Query("""
            SELECT po FROM PurchaseOrderEntity po
            WHERE (:supplierId IS NULL OR po.supplier.id = :supplierId)
              AND (:storeId IS NULL OR po.store.id = :storeId)
              AND (:status IS NULL OR po.status = :status)
              AND (:pattern IS NULL OR LOWER(po.orderNumber) LIKE :pattern)
            """)
    Page<PurchaseOrderEntity> searchPurchaseOrders(
            @Param("supplierId") String supplierId,
            @Param("storeId") String storeId,
            @Param("status") PurchaseOrderStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

}
