package com.retail.ops.pos.repository;

import com.retail.ops.pos.dto.projection.PaymentMethodSummary;
import com.retail.ops.pos.entity.SalePaymentEntity;
import com.retail.ops.pos.model.SaleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SalePaymentRepository extends JpaRepository<SalePaymentEntity, String> {

    List<SalePaymentEntity> findAllByTransactionIdOrderByCreatedAtAsc(String transactionId);

    List<SalePaymentEntity> findAllByTransactionIdInOrderByCreatedAtAsc(Collection<String> transactionIds);

    @Query("""
            SELECT new com.retail.ops.pos.dto.projection.PaymentMethodSummary(
                       sp.paymentMethod, COUNT(sp), COALESCE(SUM(sp.amount), 0))
            FROM SalePaymentEntity sp
            WHERE sp.transaction.shift.id = :shiftId
              AND sp.transaction.status <> :excludedStatus
            GROUP BY sp.paymentMethod
            ORDER BY sp.paymentMethod
            """)
    List<PaymentMethodSummary> summarizeByShiftGroupedByMethod(@Param("shiftId") String shiftId,
                                                               @Param("excludedStatus") SaleStatus excludedStatus);
}
