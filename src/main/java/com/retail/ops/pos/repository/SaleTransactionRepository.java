package com.retail.ops.pos.repository;

import com.retail.ops.pos.dto.projection.SaleStatusSummary;
import com.retail.ops.pos.entity.SaleTransactionEntity;
import com.retail.ops.pos.model.SaleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleTransactionRepository extends JpaRepository<SaleTransactionEntity, String> {

    @EntityGraph(attributePaths = {"store", "shift", "cashier", "voidedBy"})
    Optional<SaleTransactionEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"store", "shift", "cashier", "voidedBy"})
    Optional<SaleTransactionEntity> findWithDetailsByReceiptNumber(String receiptNumber);

    @EntityGraph(attributePaths = {"store", "shift", "cashier", "voidedBy"})
    Page<SaleTransactionEntity> findByShiftId(String shiftId, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "shift", "cashier", "voidedBy"})
    @Query("""
            SELECT st FROM SaleTransactionEntity st
            WHERE st.store.id = :storeId
              AND (:status IS NULL OR st.status = :status)
              AND st.transactedAt >= COALESCE(:fromDate, st.transactedAt)
              AND st.transactedAt <= COALESCE(:toDate, st.transactedAt)
            """)
    Page<SaleTransactionEntity> searchSales(
            @Param("storeId") String storeId,
            @Param("status") SaleStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );

    @Query("""
            SELECT new com.retail.ops.pos.dto.projection.SaleStatusSummary(
                       st.status, COUNT(st), COALESCE(SUM(st.grandTotal), 0),
                       COALESCE(SUM(st.discountAmount), 0), COALESCE(SUM(st.taxAmount), 0))
            FROM SaleTransactionEntity st
            WHERE st.shift.id = :shiftId
            GROUP BY st.status
            """)
    List<SaleStatusSummary> summarizeByShiftGroupedByStatus(@Param("shiftId") String shiftId);
}
