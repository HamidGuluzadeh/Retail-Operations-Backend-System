package com.retail.ops.inventory.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.staff.entity.StoreEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StockMovementEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, length = 36)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_stock_movements_store"))
    StoreEntity store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_stock_movements_product"))
    ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", foreignKey = @ForeignKey(name = "fk_stock_movements_batch"))
    InventoryBatchEntity batch;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    StockMovementType movementType;

    @Column(name = "quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal quantity;

    @Column(name = "balance_before", nullable = false, precision = 6, scale = 3)
    BigDecimal balanceBefore;

    @Column(name = "balance_after", nullable = false, precision = 6, scale = 3)
    BigDecimal balanceAfter;

    @Column(name = "unit_cost", nullable = false, precision = 5, scale = 2)
    BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", nullable = false, length = 30)
    StockReferenceType referenceType;

    @Column(name = "reference_id", length = 36)
    String referenceId;

    @Column(name = "reason", length = 500)
    String reason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by", nullable = false, updatable = false, length = 36)
    String createdBy;
}
