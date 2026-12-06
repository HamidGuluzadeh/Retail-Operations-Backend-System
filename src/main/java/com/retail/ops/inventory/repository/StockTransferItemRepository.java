package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StockTransferItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockTransferItemRepository extends JpaRepository<StockTransferItemEntity, String> {

}
