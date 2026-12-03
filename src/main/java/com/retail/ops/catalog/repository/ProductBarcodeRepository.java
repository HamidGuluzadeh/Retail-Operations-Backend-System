package com.retail.ops.catalog.repository;

import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductBarcodeRepository extends JpaRepository<ProductBarcodeEntity, String> {

    boolean existsByBarcode(String barcode);

    @EntityGraph(attributePaths = {"product", "product.category"})
    Optional<ProductBarcodeEntity> findByBarcode(String barcode);

    List<ProductBarcodeEntity> findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(String productId);

    List<ProductBarcodeEntity> findAllByProductIdInOrderByIsPrimaryDescCreatedAtAsc(Collection<String> productIds);

    Optional<ProductBarcodeEntity> findByIdAndProductId(String id, String productId);

    long countByProductId(String productId);

    @Modifying
    @Query("UPDATE ProductBarcodeEntity b SET b.isPrimary = false WHERE b.product.id = :productId AND b.isPrimary = true")
    void clearPrimaryBarcode(@Param("productId") String productId);

}
