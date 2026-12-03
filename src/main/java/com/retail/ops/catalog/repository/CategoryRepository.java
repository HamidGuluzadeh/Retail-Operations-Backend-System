package com.retail.ops.catalog.repository;

import com.retail.ops.catalog.entity.CategoryEntity;
import com.retail.ops.catalog.model.CategoryStatus;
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
public interface CategoryRepository extends JpaRepository<CategoryEntity, String> {

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = {"parent"})
    Optional<CategoryEntity> findByCode(String code);

    @EntityGraph(attributePaths = {"parent"})
    Optional<CategoryEntity> findWithParentById(String id);

    boolean existsByParentIdAndStatus(String parentId, CategoryStatus status);

    @EntityGraph(attributePaths = {"parent"})
    List<CategoryEntity> findAllByParentId(String parentId);

    @EntityGraph(attributePaths = {"parent"})
    @Query("""
            SELECT c FROM CategoryEntity c
            WHERE (:pattern IS NULL OR LOWER(c.code) LIKE :pattern OR LOWER(c.name) LIKE :pattern)
              AND (:parentId IS NULL OR c.parent.id = :parentId)
              AND (:status IS NULL OR c.status = :status)
            """)
    Page<CategoryEntity> searchCategories(
            @Param("pattern") String pattern,
            @Param("parentId") String parentId,
            @Param("status") CategoryStatus status,
            Pageable pageable
    );

}
