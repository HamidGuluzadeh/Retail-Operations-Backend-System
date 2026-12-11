package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.PurchaseOrderItemEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItemEntity, String> {

    @EntityGraph(attributePaths = {"product"})
    List<PurchaseOrderItemEntity> findAllByPurchaseOrderIdOrderByCreatedAtAsc(String purchaseOrderId);

    @EntityGraph(attributePaths = {"product"})
    List<PurchaseOrderItemEntity> findAllByPurchaseOrderIdInOrderByCreatedAtAsc(List<String> purchaseOrderIds);

    @EntityGraph(attributePaths = {"product"})
    Optional<PurchaseOrderItemEntity> findWithProductByIdAndPurchaseOrderId(String id, String purchaseOrderId);

    boolean existsByPurchaseOrderIdAndProductId(String purchaseOrderId, String productId);

    long countByPurchaseOrderId(String purchaseOrderId);

}