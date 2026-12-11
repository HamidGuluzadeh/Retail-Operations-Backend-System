package com.retail.ops.pos.entity;

import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.entity.StoreEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cashier_shifts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CashierShiftEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    StoreEntity store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "register_id", nullable = false)
    CashRegisterEntity register;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cashier_id", nullable = false)
    EmployeeEntity cashier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by_id")
    EmployeeEntity closedBy;

    @Column(name = "shift_number", nullable = false, unique = true, length = 40)
    String shiftNumber;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    ShiftStatus status = ShiftStatus.OPEN;

    @Column(name = "opened_at", nullable = false)
    Instant openedAt;

    @Column(name = "closed_at")
    Instant closedAt;

    @Column(name = "opening_float", nullable = false, precision = 10, scale = 2)
    BigDecimal openingFloat;

    @Builder.Default
    @Column(name = "expected_cash", nullable = false, precision = 10, scale = 2)
    BigDecimal expectedCash = BigDecimal.ZERO;

    @Column(name = "counted_cash", precision = 10, scale = 2)
    BigDecimal countedCash;

    @Column(name = "cash_variance", precision = 10, scale = 2)
    BigDecimal cashVariance;

    @Builder.Default
    @Column(name = "total_cash_sales", nullable = false, precision = 10, scale = 2)
    BigDecimal totalCashSales = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "total_card_sales", nullable = false, precision = 10, scale = 2)
    BigDecimal totalCardSales = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "total_other_sales", nullable = false, precision = 10, scale = 2)
    BigDecimal totalOtherSales = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "total_refunds", nullable = false, precision = 10, scale = 2)
    BigDecimal totalRefunds = BigDecimal.ZERO;

    @Column(name = "notes", length = 500)
    String notes;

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