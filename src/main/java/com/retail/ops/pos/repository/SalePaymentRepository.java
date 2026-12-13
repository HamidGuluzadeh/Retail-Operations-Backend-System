package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SalePaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SalePaymentRepository extends JpaRepository<SalePaymentEntity, String> {

    List<SalePaymentEntity> findAllByTransactionIdOrderByCreatedAtAsc(String transactionId);

    List<SalePaymentEntity> findAllByTransactionIdInOrderByCreatedAtAsc(Collection<String> transactionIds);

}
