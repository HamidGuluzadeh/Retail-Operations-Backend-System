package com.retail.ops.supply.entity;

import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "goods_receipts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class GoodsReceiptEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "receipt_number", nullable = false, unique = true, length = 32)
    String receiptNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    PurchaseOrderEntity purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    StoreEntity store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    SupplierEntity supplier;

    @Column(name = "supplier_invoice_number", length = 64)
    String supplierInvoiceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    GoodsReceiptStatus status;

    @Column(name = "received_date", nullable = false)
    LocalDate receivedDate;

    @Builder.Default
    @Column(name = "total_amount", nullable = false, precision = 7, scale = 2)
    BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "completed_at")
    Instant completedAt;

    @Column(name = "completed_by", length = 36)
    String completedBy;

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