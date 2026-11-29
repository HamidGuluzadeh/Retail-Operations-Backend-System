package com.retail.ops.auth.repository;

import com.retail.ops.auth.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, String> {

    Optional<RefreshTokenEntity> findByTokenHashAndRevokedAtIsNull(String tokenHash);

    @Modifying
    @Query("""
            UPDATE RefreshTokenEntity r
            SET r.revokedAt = :revokedAt
            WHERE r.user.id = :userId AND r.revokedAt IS NULL
            """)
    void revokeAllActiveTokensByUserId(@Param("userId") String userId, @Param("revokedAt") Instant revokedAt);

}
