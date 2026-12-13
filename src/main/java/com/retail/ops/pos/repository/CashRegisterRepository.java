package com.retail.ops.pos.repository;

import com.retail.ops.pos.entity.CashRegisterEntity;
import com.retail.ops.pos.model.RegisterStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CashRegisterRepository extends JpaRepository<CashRegisterEntity, String> {

    @EntityGraph(attributePaths = {"store"})
    Optional<CashRegisterEntity> findWithStoreById(String id);

    @EntityGraph(attributePaths = {"store"})
    Optional<CashRegisterEntity> findByStoreIdAndRegisterCode(String storeId, String registerCode);

    boolean existsByStoreIdAndRegisterCode(String storeId, String registerCode);

    boolean existsByStoreIdAndRegisterCodeAndIdNot(String storeId, String registerCode, String id);

    @EntityGraph(attributePaths = {"store"})
    Page<CashRegisterEntity> findByStoreId(String storeId, Pageable pageable);

    @EntityGraph(attributePaths = {"store"})
    List<CashRegisterEntity> findByStoreIdAndStatus(String storeId, RegisterStatus status);

}
