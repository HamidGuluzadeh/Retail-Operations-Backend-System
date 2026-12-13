package com.retail.ops.auth.repository;

import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {

    @EntityGraph(attributePaths = {"employee", "employee.store"})
    Optional<UserEntity> findByUsername(String username);

    @EntityGraph(attributePaths = {"employee", "employee.store"})
    @Query("""
            SELECT u FROM UserEntity u
            WHERE u.employee.store.id = :storeId
              AND (:role IS NULL OR u.employee.role = :role)
              AND (:status IS NULL OR u.employee.status = :status)
            """)
    Page<UserEntity> findAllByStoreIdAndFilters(
            @Param("storeId") String storeId,
            @Param("role") EmployeeRole role,
            @Param("status") EmployeeStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"employee", "employee.store"})
    Optional<UserEntity> findWithEmployeeById(String id);

    boolean existsByUsername(String username);

    boolean existsByEmployeeId(String employeeId);

    boolean existsByUsernameAndIdNot(String username, String id);
    
}
