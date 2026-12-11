package com.retail.ops.pos.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.entity.StoreProductEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sale_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SaleItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    SaleTransactionEntity transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_product_id", nullable = false)
    StoreProductEntity storeProduct;

    @Column(name = "scanned_barcode", length = 64)
    String scannedBarcode;

    @Column(name = "quantity", nullable = false, precision = 10, scale = 3)
    BigDecimal quantity;

    @Builder.Default
    @Column(name = "returned_quantity", nullable = false, precision = 10, scale = 3)
    BigDecimal returnedQuantity = BigDecimal.ZERO;

    @Column(name = "unit_price", nullable = false, precision = 8, scale = 2)
    BigDecimal unitPrice;

    @Column(name = "unit_cost_snapshot", nullable = false, precision = 8, scale = 2)
    BigDecimal unitCostSnapshot;

    @Builder.Default
    @Column(name = "discount_amount", nullable = false, precision = 8, scale = 2)
    BigDecimal discountAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    BigDecimal lineTotal;

    @Version
    @Column(name = "version", nullable = false)
    Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by", length = 36, nullable = false, updatable = false)
    String createdBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    Instant updatedAt;

    @Column(name = "updated_by", length = 36)
    String updatedBy;
}