package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.GoodsReceiptItemEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GoodsReceiptItemRepository extends JpaRepository<GoodsReceiptItemEntity, String> {

    @EntityGraph(attributePaths = {"product", "purchaseOrderItem"})
    List<GoodsReceiptItemEntity> findAllByGoodsReceiptIdOrderByCreatedAtAsc(String goodsReceiptId);

    @EntityGraph(attributePaths = {"product", "purchaseOrderItem"})
    List<GoodsReceiptItemEntity> findAllByGoodsReceiptIdInOrderByCreatedAtAsc(List<String> goodsReceiptIds);

    @EntityGraph(attributePaths = {"product", "purchaseOrderItem"})
    Optional<GoodsReceiptItemEntity> findWithDetailsByIdAndGoodsReceiptId(String id, String goodsReceiptId);

    long countByGoodsReceiptId(String goodsReceiptId);

}