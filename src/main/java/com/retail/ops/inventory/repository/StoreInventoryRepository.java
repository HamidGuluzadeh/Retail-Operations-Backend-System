package com.retail.ops.inventory.repository;

import com.retail.ops.inventory.entity.StoreInventoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StoreInventoryRepository extends JpaRepository<StoreInventoryEntity, String> {

}
