package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleTransactionRepository extends JpaRepository<SaleTransactionEntity, String> {

}
