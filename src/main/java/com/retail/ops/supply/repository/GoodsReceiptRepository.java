package com.retail.ops.supply.repository;

import com.retail.ops.supply.entity.GoodsReceiptEntity;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GoodsReceiptRepository extends JpaRepository<GoodsReceiptEntity, String> {

    @EntityGraph(attributePaths = {"purchaseOrder", "store", "supplier"})
    Optional<GoodsReceiptEntity> findWithDetailsById(String id);

    @EntityGraph(attributePaths = {"purchaseOrder", "store", "supplier"})
    Optional<GoodsReceiptEntity> findWithDetailsByReceiptNumber(String receiptNumber);

    boolean existsByPurchaseOrderIdAndStatus(String purchaseOrderId, GoodsReceiptStatus status);

    boolean existsByPurchaseOrderIdAndStatusNot(String purchaseOrderId, GoodsReceiptStatus status);

    @EntityGraph(attributePaths = {"purchaseOrder", "store", "supplier"})
    List<GoodsReceiptEntity> findAllByPurchaseOrderIdOrderByCreatedAtDesc(String purchaseOrderId);

    @EntityGraph(attributePaths = {"purchaseOrder", "store", "supplier"})
    @Query("""
            SELECT gr FROM GoodsReceiptEntity gr
            WHERE (:purchaseOrderId IS NULL OR gr.purchaseOrder.id = :purchaseOrderId)
              AND (:storeId IS NULL OR gr.store.id = :storeId)
              AND (:supplierId IS NULL OR gr.supplier.id = :supplierId)
              AND (:status IS NULL OR gr.status = :status)
              AND (:pattern IS NULL OR LOWER(gr.receiptNumber) LIKE :pattern
                   OR LOWER(gr.supplierInvoiceNumber) LIKE :pattern)
            """)
    Page<GoodsReceiptEntity> searchGoodsReceipts(
            @Param("purchaseOrderId") String purchaseOrderId,
            @Param("storeId") String storeId,
            @Param("supplierId") String supplierId,
            @Param("status") GoodsReceiptStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

}
