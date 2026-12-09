package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StockTransferEntity;
import com.retail.ops.inventory.model.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StockTransferRepository extends JpaRepository<StockTransferEntity, String> {

    boolean existsByTransferNumber(String transferNumber);

    @EntityGraph(attributePaths = {"sourceStore", "targetStore"})
    Optional<StockTransferEntity> findWithStoresById(String id);

    @EntityGraph(attributePaths = {"sourceStore", "targetStore"})
    Optional<StockTransferEntity> findByTransferNumber(String transferNumber);

    @EntityGraph(attributePaths = {"sourceStore", "targetStore"})
    @Query("""
            SELECT st FROM StockTransferEntity st
            WHERE (:sourceStoreId IS NULL OR st.sourceStore.id = :sourceStoreId)
              AND (:targetStoreId IS NULL OR st.targetStore.id = :targetStoreId)
              AND (:status IS NULL OR st.status = :status)
              AND (:pattern IS NULL OR LOWER(st.transferNumber) LIKE :pattern)
            """)
    Page<StockTransferEntity> searchTransfers(
            @Param("sourceStoreId") String sourceStoreId,
            @Param("targetStoreId") String targetStoreId,
            @Param("status") TransferStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

}