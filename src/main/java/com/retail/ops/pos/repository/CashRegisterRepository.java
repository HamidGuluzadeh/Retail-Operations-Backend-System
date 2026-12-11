package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashRegisterEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CashRegisterRepository extends JpaRepository<CashRegisterEntity, String> {

}
