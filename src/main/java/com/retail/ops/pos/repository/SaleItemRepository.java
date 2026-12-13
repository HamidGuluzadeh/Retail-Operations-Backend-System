package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleItemEntity;
import com.retail.ops.pos.model.SaleStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItemEntity, String> {

    @EntityGraph(attributePaths = {"product", "storeProduct"})
    List<SaleItemEntity> findAllByTransactionIdOrderByCreatedAtAsc(String transactionId);

    @EntityGraph(attributePaths = {"product", "storeProduct"})
    List<SaleItemEntity> findAllByTransactionIdInOrderByCreatedAtAsc(Collection<String> transactionIds);

    @Query("""
            SELECT COALESCE(SUM(si.discountAmount), 0)
            FROM SaleItemEntity si
            WHERE si.transaction.shift.id = :shiftId
              AND si.transaction.status <> :excludedStatus
            """)
    BigDecimal sumLineDiscountsByShift(@Param("shiftId") String shiftId,
                                       @Param("excludedStatus") SaleStatus excludedStatus);
}
