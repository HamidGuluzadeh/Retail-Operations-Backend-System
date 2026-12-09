package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StoreInventoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StoreInventoryRepository extends JpaRepository<StoreInventoryEntity, String> {

    boolean existsByStoreIdAndProductId(String storeId, String productId);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<StoreInventoryEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<StoreInventoryEntity> findByStoreIdAndProductId(String storeId, String productId);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    List<StoreInventoryEntity> findAllByStoreIdAndProductIdIn(String storeId, Collection<String> productIds);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    @Query("""
            SELECT si FROM StoreInventoryEntity si
            WHERE si.store.id = :storeId
              AND (:pattern IS NULL OR LOWER(si.product.sku) LIKE :pattern OR LOWER(si.product.name) LIKE :pattern)
              AND (:categoryId IS NULL OR si.product.category.id = :categoryId)
              AND (:lowStockOnly = false OR (si.quantityOnHand - si.reservedQuantity) <= si.minStockLevel)
            """)
    Page<StoreInventoryEntity> searchStoreInventories(
            @Param("storeId") String storeId,
            @Param("pattern") String pattern,
            @Param("categoryId") String categoryId,
            @Param("lowStockOnly") boolean lowStockOnly,
            Pageable pageable
    );

}