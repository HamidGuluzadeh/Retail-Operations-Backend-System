package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.model.BatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatchEntity, String> {

    boolean existsByStoreIdAndProductIdAndBatchNumber(String storeId, String productId, String batchNumber);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<InventoryBatchEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<InventoryBatchEntity> findByStoreIdAndProductIdAndBatchNumber(String storeId, String productId, String batchNumber);

    @Query("""
            SELECT b FROM InventoryBatchEntity b
            WHERE b.store.id = :storeId
              AND b.product.id = :productId
              AND b.status IN :statuses
              AND b.remainingQuantity > 0
            ORDER BY b.expiryDate ASC NULLS LAST, b.createdAt ASC
            """)
    List<InventoryBatchEntity> findAllocatableBatchesFefo(
            @Param("storeId") String storeId,
            @Param("productId") String productId,
            @Param("statuses") Collection<BatchStatus> statuses
    );

    List<InventoryBatchEntity> findAllByStatusInAndExpiryDateBefore(Collection<BatchStatus> statuses, LocalDate date);

    List<InventoryBatchEntity> findAllByStatusAndExpiryDateBetween(BatchStatus status, LocalDate startDate, LocalDate endDate);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    @Query("""
            SELECT b FROM InventoryBatchEntity b
            WHERE b.store.id = :storeId
              AND (:productId IS NULL OR b.product.id = :productId)
              AND (:status IS NULL OR b.status = :status)
              AND (:pattern IS NULL OR LOWER(b.batchNumber) LIKE :pattern OR LOWER(b.product.sku) LIKE :pattern OR LOWER(b.product.name) LIKE :pattern)
            """)
    Page<InventoryBatchEntity> searchBatches(
            @Param("storeId") String storeId,
            @Param("productId") String productId,
            @Param("status") BatchStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

}