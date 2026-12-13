package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleItemEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItemEntity, String> {

    @EntityGraph(attributePaths = {"product", "storeProduct"})
    List<SaleItemEntity> findAllByTransactionIdOrderByCreatedAtAsc(String transactionId);

    @EntityGraph(attributePaths = {"product", "storeProduct"})
    List<SaleItemEntity> findAllByTransactionIdInOrderByCreatedAtAsc(Collection<String> transactionIds);

}
