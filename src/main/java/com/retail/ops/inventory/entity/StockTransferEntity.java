package com.retail.ops.inventory.entity;

import com.retail.ops.inventory.model.TransferStatus;
import com.retail.ops.staff.entity.StoreEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "stock_transfers")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StockTransferEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, length = 36)
    String id;

    @Column(name = "transfer_number", nullable = false, length = 40)
    String transferNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_store_id", nullable = false)
    StoreEntity sourceStore;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_store_id", nullable = false)
    StoreEntity targetStore;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    TransferStatus status;

    @Column(name = "notes", length = 500)
    String notes;

    @Column(name = "approved_at")
    Instant approvedAt;

    @Column(name = "approved_by", length = 36)
    String approvedBy;

    @Column(name = "shipped_at")
    Instant shippedAt;

    @Column(name = "shipped_by", length = 36)
    String shippedBy;

    @Column(name = "received_at")
    Instant receivedAt;

    @Column(name = "received_by", length = 36)
    String receivedBy;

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
