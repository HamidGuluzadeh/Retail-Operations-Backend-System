package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StockTransferEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockTransferRepository extends JpaRepository<StockTransferEntity, String> {

}
