package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.SaleReturnEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleReturnRepository extends JpaRepository<SaleReturnEntity, String> {

}
