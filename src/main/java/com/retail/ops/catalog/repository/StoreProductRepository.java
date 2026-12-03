package com.retail.ops.catalog.repository;

import com.retail.ops.catalog.entity.StoreProductEntity;
import com.retail.ops.catalog.model.StoreProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface StoreProductRepository extends JpaRepository<StoreProductEntity, String> {

    boolean existsByStoreIdAndProductId(String storeId, String productId);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<StoreProductEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    Optional<StoreProductEntity> findByStoreIdAndProductId(String storeId, String productId);

    @EntityGraph(attributePaths = {"store", "product", "product.category"})
    @Query("""
            SELECT sp FROM StoreProductEntity sp
            WHERE sp.store.id = :storeId
              AND (:pattern IS NULL OR LOWER(sp.product.sku) LIKE :pattern OR LOWER(sp.product.name) LIKE :pattern)
              AND (:categoryId IS NULL OR sp.product.category.id = :categoryId)
              AND (:status IS NULL OR sp.status = :status)
            """)
    Page<StoreProductEntity> searchStoreProducts(
            @Param("storeId") String storeId,
            @Param("pattern") String pattern,
            @Param("categoryId") String categoryId,
            @Param("status") StoreProductStatus status,
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE StoreProductEntity sp
            SET sp.sellingPrice = :basePrice,
                sp.updatedAt = CURRENT_TIMESTAMP,
                sp.updatedBy = :updatedBy
            WHERE sp.product.id = :productId
              AND sp.status <> :excludedStatus
            """)
    void syncBasePriceByProductId(
            @Param("productId") String productId,
            @Param("basePrice") BigDecimal basePrice,
            @Param("excludedStatus") StoreProductStatus excludedStatus,
            @Param("updatedBy") String updatedBy
    );

    @Modifying
    @Query("""
            UPDATE StoreProductEntity sp
            SET sp.status = :delistedStatus,
                sp.updatedAt = CURRENT_TIMESTAMP,
                sp.updatedBy = :updatedBy
            WHERE sp.product.id = :productId
              AND sp.status <> :delistedStatus
            """)
    void delistAllByProductId(
            @Param("productId") String productId,
            @Param("delistedStatus") StoreProductStatus delistedStatus,
            @Param("updatedBy") String updatedBy
    );

}
