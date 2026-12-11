package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleReturnItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleReturnItemRepository extends JpaRepository<SaleReturnItemEntity, String> {

}
