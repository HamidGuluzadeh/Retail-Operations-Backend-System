package com.retail.ops.catalog.repository;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, String> {

    boolean existsBySku(String sku);

    @EntityGraph(attributePaths = {"category"})
    Optional<ProductEntity> findWithCategoryById(String id);

    @EntityGraph(attributePaths = {"category"})
    Optional<ProductEntity> findBySku(String sku);

    boolean existsByCategoryIdAndStatusNot(String categoryId, ProductStatus status);

    @EntityGraph(attributePaths = {"category"})
    @Query("""
            SELECT p FROM ProductEntity p
            WHERE (:pattern IS NULL OR LOWER(p.sku) LIKE :pattern OR LOWER(p.name) LIKE :pattern OR LOWER(p.brand) LIKE :pattern)
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:brand IS NULL OR LOWER(p.brand) = :brand)
              AND (:status IS NULL OR p.status = :status)
            """)
    Page<ProductEntity> searchProducts(
            @Param("pattern") String pattern,
            @Param("categoryId") String categoryId,
            @Param("brand") String brand,
            @Param("status") ProductStatus status,
            Pageable pageable
    );

}
