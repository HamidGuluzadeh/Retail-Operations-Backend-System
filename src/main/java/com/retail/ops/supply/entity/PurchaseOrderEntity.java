package com.retail.ops.supply.entity;

import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PurchaseOrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "order_number", nullable = false, unique = true, length = 32)
    String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    SupplierEntity supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    StoreEntity store;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    PurchaseOrderStatus status;

    @Column(name = "expected_delivery_date")
    LocalDate expectedDeliveryDate;

    @Builder.Default
    @Column(name = "total_amount", nullable = false, precision = 7, scale = 2)
    BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "approved_at")
    Instant approvedAt;

    @Column(name = "approved_by", length = 36)
    String approvedBy;

    @Column(name = "ordered_at")
    Instant orderedAt;

    @Column(name = "ordered_by", length = 36)
    String orderedBy;

    @Column(name = "notes", columnDefinition = "TEXT")
    String notes;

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