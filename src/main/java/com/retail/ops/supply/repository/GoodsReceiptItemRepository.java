package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.GoodsReceiptItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GoodsReceiptItemRepository extends JpaRepository<GoodsReceiptItemEntity, String> {

}
