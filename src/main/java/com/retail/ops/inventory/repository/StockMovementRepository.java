package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StockMovementEntity;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovementEntity, String> {

    @EntityGraph(attributePaths = {"store", "product", "batch"})
    List<StockMovementEntity> findAllByReferenceTypeAndReferenceIdOrderByCreatedAtAsc(
            StockReferenceType referenceType,
            String referenceId
    );

    @EntityGraph(attributePaths = {"store", "product", "batch"})
    @Query("""
            SELECT sm FROM StockMovementEntity sm
            WHERE sm.store.id = :storeId
              AND (:productId IS NULL OR sm.product.id = :productId)
              AND (:movementType IS NULL OR sm.movementType = :movementType)
              AND (:referenceType IS NULL OR sm.referenceType = :referenceType)
              AND (:fromDate IS NULL OR sm.createdAt >= :fromDate)
              AND (:toDate IS NULL OR sm.createdAt <= :toDate)
            """)
    Page<StockMovementEntity> searchMovements(
            @Param("storeId") String storeId,
            @Param("productId") String productId,
            @Param("movementType") StockMovementType movementType,
            @Param("referenceType") StockReferenceType referenceType,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );

}