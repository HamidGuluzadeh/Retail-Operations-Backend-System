package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashierShiftEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CashierShiftRepository extends JpaRepository<CashierShiftEntity, String> {

}
