package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashMovementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CashMovementRepository extends JpaRepository<CashMovementEntity, String> {

}
