package com.retail.ops.supply.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "goods_receipt_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class GoodsReceiptItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    GoodsReceiptEntity goodsReceipt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_item_id", nullable = false)
    PurchaseOrderItemEntity purchaseOrderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    ProductEntity product;

    @Column(name = "batch_number", length = 64)
    String batchNumber;

    @Column(name = "manufacture_date")
    LocalDate manufactureDate;

    @Column(name = "expiry_date")
    LocalDate expiryDate;

    @Column(name = "received_quantity", nullable = false, precision = 10, scale = 3)
    BigDecimal receivedQuantity;

    @Column(name = "unit_cost", nullable = false, precision = 6, scale = 2)
    BigDecimal unitCost;

    @Column(name = "line_total", nullable = false, precision = 7, scale = 2)
    BigDecimal lineTotal;

    @Version
    @Column(name = "version", nullable = false)
    Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by", length = 36)
    String createdBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    Instant updatedAt;

    @Column(name = "updated_by", length = 36)
    String updatedBy;
}