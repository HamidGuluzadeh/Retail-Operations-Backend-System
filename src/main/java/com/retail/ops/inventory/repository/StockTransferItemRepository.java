package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StockTransferItemEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StockTransferItemRepository extends JpaRepository<StockTransferItemEntity, String> {

    boolean existsByTransferIdAndProductId(String transferId, String productId);

    @EntityGraph(attributePaths = {"product", "product.category", "batch"})
    Optional<StockTransferItemEntity> findWithDetailsByIdAndTransferId(String id, String transferId);

    @EntityGraph(attributePaths = {"product", "product.category", "batch"})
    List<StockTransferItemEntity> findAllByTransferIdOrderByCreatedAtAsc(String transferId);

    @EntityGraph(attributePaths = {"product", "product.category", "batch"})
    List<StockTransferItemEntity> findAllByTransferIdInOrderByCreatedAtAsc(Collection<String> transferIds);

    long countByTransferId(String transferId);

}