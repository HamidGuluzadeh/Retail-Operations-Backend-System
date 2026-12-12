package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashMovementEntity;
import com.retail.ops.pos.model.CashMovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface CashMovementRepository extends JpaRepository<CashMovementEntity, String> {

    @EntityGraph(attributePaths = {"shift", "performedBy", "approvedBy"})
    Page<CashMovementEntity> findByShiftId(String shiftId, Pageable pageable);

    @EntityGraph(attributePaths = {"shift", "performedBy", "approvedBy"})
    List<CashMovementEntity> findByShiftIdOrderByCreatedAtAsc(String shiftId);

    @Query("""
            SELECT COALESCE(SUM(cm.amount), 0)
            FROM CashMovementEntity cm
            WHERE cm.shift.id = :shiftId
              AND cm.movementType = :movementType
            """)
    BigDecimal sumAmountByShiftIdAndType(@Param("shiftId") String shiftId,
                                         @Param("movementType") CashMovementType movementType);

}