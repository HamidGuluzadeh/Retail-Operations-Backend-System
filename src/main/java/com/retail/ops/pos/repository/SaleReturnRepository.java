package com.retail.ops.pos.repository;

import com.retail.ops.pos.dto.projection.PaymentMethodSummary;
import com.retail.ops.pos.entity.SaleReturnEntity;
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
public interface SaleReturnRepository extends JpaRepository<SaleReturnEntity, String> {

    @EntityGraph(attributePaths = {"originalTransaction", "store", "shift", "processedBy", "approvedBy"})
    Optional<SaleReturnEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"originalTransaction", "store", "shift", "processedBy", "approvedBy"})
    Optional<SaleReturnEntity> findWithDetailsByReturnNumber(String returnNumber);

    @EntityGraph(attributePaths = {"originalTransaction", "store", "shift", "processedBy", "approvedBy"})
    Page<SaleReturnEntity> findByStoreId(String storeId, Pageable pageable);

    @EntityGraph(attributePaths = {"originalTransaction", "store", "shift", "processedBy", "approvedBy"})
    Page<SaleReturnEntity> findByShiftId(String shiftId, Pageable pageable);

    @EntityGraph(attributePaths = {"originalTransaction", "store", "shift", "processedBy", "approvedBy"})
    List<SaleReturnEntity> findAllByOriginalTransactionIdOrderByCreatedAtDesc(String originalTransactionId);

    boolean existsByOriginalTransactionId(String originalTransactionId);

    @Query("""
            SELECT new com.retail.ops.pos.dto.projection.PaymentMethodSummary(
                       sr.refundMethod, COUNT(sr), COALESCE(SUM(sr.totalRefundAmount), 0))
            FROM SaleReturnEntity sr
            WHERE sr.shift.id = :shiftId
            GROUP BY sr.refundMethod
            ORDER BY sr.refundMethod
            """)
    List<PaymentMethodSummary> summarizeRefundsByShiftGroupedByMethod(@Param("shiftId") String shiftId);
}
