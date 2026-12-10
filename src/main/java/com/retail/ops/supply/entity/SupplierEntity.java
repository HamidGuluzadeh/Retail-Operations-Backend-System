package com.retail.ops.supply.entity;

import com.retail.ops.supply.model.SupplierStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "suppliers")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SupplierEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "code", nullable = false, unique = true, length = 32)
    String code;

    @Column(name = "name", nullable = false, length = 100)
    String name;

    @Column(name = "tax_id", unique = true, length = 32)
    String taxId;

    @Column(name = "contact_person", length = 50)
    String contactPerson;

    @Column(name = "phone", length = 20)
    String phone;

    @Column(name = "email", length = 50)
    String email;

    @Column(name = "address", columnDefinition = "TEXT")
    String address;

    @Builder.Default
    @Column(name = "payment_terms_days", nullable = false)
    Integer paymentTermsDays = 0;

    @Builder.Default
    @Column(name = "lead_time_days", nullable = false)
    Integer leadTimeDays = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    SupplierStatus status;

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