package com.retail.ops.catalog.entity;

import com.retail.ops.catalog.model.BarcodeType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "product_barcodes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductBarcodeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    ProductEntity product;

    @Column(name = "barcode", length = 50, nullable = false, unique = true)
    String barcode;

    @Enumerated(EnumType.STRING)
    @Column(name = "barcode_type", length = 20, nullable = false)
    BarcodeType barcodeType;

    @Builder.Default
    @Column(name = "is_primary", nullable = false)
    Boolean isPrimary = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by", length = 36, nullable = false, updatable = false)
    String createdBy;
}
