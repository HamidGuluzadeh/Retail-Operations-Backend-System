package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.model.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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
    Page<CashierShiftEntity> findByStoreId(String storeId, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Page<CashierShiftEntity> findByStoreIdAndStatus(String storeId, ShiftStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"store", "register", "cashier", "closedBy"})
    Page<CashierShiftEntity> findByStoreIdAndOpenedAtBetween(String storeId, Instant start, Instant end, Pageable pageable);

}