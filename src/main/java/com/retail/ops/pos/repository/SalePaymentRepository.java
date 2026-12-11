package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SalePaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SalePaymentRepository extends JpaRepository<SalePaymentEntity, String> {

}
