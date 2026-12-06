package com.retail.ops.inventory.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_transfer_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StockTransferItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, length = 36)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transfer_id", nullable = false)
    StockTransferEntity transfer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    InventoryBatchEntity batch;

    @Column(name = "requested_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal requestedQuantity;

    @Builder.Default
    @Column(name = "shipped_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal shippedQuantity = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "received_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal receivedQuantity = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, precision = 5, scale = 2)
    BigDecimal unitCost;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by", nullable = false, updatable = false, length = 36)
    String createdBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    Instant updatedAt;

    @Column(name = "updated_by", length = 36)
    String updatedBy;
}
