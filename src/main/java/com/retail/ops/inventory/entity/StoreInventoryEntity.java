package com.retail.ops.inventory.entity;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.staff.entity.StoreEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "store_inventories")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StoreInventoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    StoreEntity store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    ProductEntity product;

    @Builder.Default
    @Column(name = "quantity_on_hand", nullable = false, precision = 6, scale = 3)
    BigDecimal quantityOnHand = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "reserved_quantity", nullable = false, precision = 6, scale = 3)
    BigDecimal reservedQuantity = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "min_stock_level", nullable = false, precision = 6, scale = 3)
    BigDecimal minStockLevel = BigDecimal.ZERO;

    @Column(name = "max_stock_level", precision = 6, scale = 3)
    BigDecimal maxStockLevel;

    @Builder.Default
    @Column(name = "average_cost", nullable = false, precision = 5, scale = 2)
    BigDecimal averageCost = BigDecimal.ZERO;

    @Column(name = "last_counted_at")
    Instant lastCountedAt;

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
