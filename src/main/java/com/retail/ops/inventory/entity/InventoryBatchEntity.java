package com.retail.ops.inventory.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.staff.entity.StoreEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "inventory_batches")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InventoryBatchEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, length = 36)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_inventory_batches_store"))
    StoreEntity store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_inventory_batches_product"))
    ProductEntity product;

    @Column(name = "batch_number", nullable = false, length = 60)
    String batchNumber;

    @Column(name = "manufacture_date")
    LocalDate manufactureDate;

    @Column(name = "expiry_date")
    LocalDate expiryDate;

    @Column(name = "initial_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal initialQuantity;

    @Column(name = "remaining_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal remainingQuantity;

    @Column(name = "unit_cost", nullable = false, precision = 5, scale = 2)
    BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    BatchStatus status;

    @Version
    @Column(name = "version", nullable = false)
    Long version;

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
