package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.SupplierEntity;
import com.retail.ops.supply.model.SupplierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<SupplierEntity, String> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByTaxId(String taxId);

    boolean existsByTaxIdAndIdNot(String taxId, String id);

    Optional<SupplierEntity> findByCodeIgnoreCase(String code);

    @Query("""
            SELECT s FROM SupplierEntity s
            WHERE (:status IS NULL OR s.status = :status)
              AND (:pattern IS NULL
                   OR LOWER(s.name) LIKE :pattern
                   OR LOWER(s.code) LIKE :pattern
                   OR LOWER(s.taxId) LIKE :pattern)
            """)
    Page<SupplierEntity> searchSuppliers(
            @Param("status") SupplierStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

}