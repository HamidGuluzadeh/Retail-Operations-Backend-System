package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.InventoryBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryBatchRepository extends JpaRepository<InventoryBatchEntity, String> {

}
