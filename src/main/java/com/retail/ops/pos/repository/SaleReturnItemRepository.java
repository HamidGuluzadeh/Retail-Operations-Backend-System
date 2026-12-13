package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleReturnItemEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface SaleReturnItemRepository extends JpaRepository<SaleReturnItemEntity, String> {

    @EntityGraph(attributePaths = {"saleItem", "product"})
    List<SaleReturnItemEntity> findAllBySaleReturnIdOrderByCreatedAtAsc(String saleReturnId);

    @EntityGraph(attributePaths = {"saleItem", "product"})
    List<SaleReturnItemEntity> findAllBySaleReturnIdInOrderByCreatedAtAsc(Collection<String> saleReturnIds);

    @Query("""
            SELECT COALESCE(SUM(sri.refundAmount), 0)
            FROM SaleReturnItemEntity sri
            WHERE sri.saleItem.id = :saleItemId
            """)
    BigDecimal sumRefundAmountBySaleItemId(@Param("saleItemId") String saleItemId);

}
