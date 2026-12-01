package com.retail.ops.catalog.entity;

import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.UnitOfMeasure;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "sku", length = 50, unique = true, nullable = false)
    String sku;

    @Column(name = "name", length = 200, nullable = false)
    String name;

    @Column(name = "description", length = 500)
    String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    CategoryEntity category;

    @Column(name = "brand", length = 100)
    String brand;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_of_measure", length = 20, nullable = false)
    UnitOfMeasure unitOfMeasure;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_condition", length = 30, nullable = false)
    StorageCondition storageCondition;

    @Column(name = "shelf_life_days", nullable = false)
    Integer shelfLifeDays;

    @Column(name = "vat_rate", nullable = false, precision = 4, scale = 2)
    BigDecimal vatRate;

    @Column(name = "cost_price", nullable = false, precision = 5, scale = 2)
    BigDecimal costPrice;

    @Column(name = "base_selling_price", nullable = false, precision = 5, scale = 2)
    BigDecimal baseSellingPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    ProductStatus status;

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
