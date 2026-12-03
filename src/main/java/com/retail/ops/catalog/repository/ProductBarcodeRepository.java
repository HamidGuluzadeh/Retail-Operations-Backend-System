package com.retail.ops.catalog.repository;

import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductBarcodeRepository extends JpaRepository<ProductBarcodeEntity, String> {

}
