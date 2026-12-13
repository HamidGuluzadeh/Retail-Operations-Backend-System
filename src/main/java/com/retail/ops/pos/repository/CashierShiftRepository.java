package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.model.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface CashierShiftRepository extends JpaRepository<CashierShiftEntity, String> {

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Optional<CashierShiftEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Optional<CashierShiftEntity> findByShiftNumber(String shiftNumber);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Optional<CashierShiftEntity> findByRegisterIdAndStatus(String registerId, ShiftStatus status);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Optional<CashierShiftEntity> findByCashierIdAndStatus(String cashierId, ShiftStatus status);

    boolean existsByRegisterIdAndStatus(String registerId, ShiftStatus status);

    boolean existsByCashierIdAndStatus(String cashierId, ShiftStatus status);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    @Query("""
            SELECT cs FROM CashierShiftEntity cs
            WHERE cs.store.id = :storeId
              AND (:status IS NULL OR cs.status = :status)
              AND cs.openedAt >= COALESCE(:fromDate, cs.openedAt)
              AND cs.openedAt <= COALESCE(:toDate, cs.openedAt)
            """)
    Page<CashierShiftEntity> searchShifts(
            @Param("storeId") String storeId,
            @Param("status") ShiftStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );

}
