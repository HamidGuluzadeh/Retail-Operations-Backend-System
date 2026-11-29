package com.retail.ops.auth.service.implement;

import com.retail.ops.auth.dto.request.LoginRequestDto;
import com.retail.ops.auth.dto.request.RefreshRequestDto;
import com.retail.ops.auth.dto.response.AuthResponseDto;
import com.retail.ops.auth.entity.RefreshTokenEntity;
import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.repository.RefreshTokenRepository;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.auth.service.AuthService;
import com.retail.ops.auth.service.JwtService;
import com.retail.ops.common.config.jwt.JwtProperties;
import com.retail.ops.common.exception.UnauthorizedException;
import com.retail.ops.staff.model.EmployeeStatus;
import com.retail.ops.staff.repository.EmployeeRepository;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthServiceImpl implements AuthService {
    RefreshTokenRepository refreshTokenRepository;
    UserRepository userRepository;
    EmployeeRepository employeeRepository;
    JwtService jwtService;
    PasswordEncoder passwordEncoder;
    JwtProperties jwtProperties;

    @Override
    @Transactional
    public AuthResponseDto login(LoginRequestDto request) {
        UserEntity userEntity = userRepository.findByUsername(request.username().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Email və ya şifrə yanlışdır"));

        if (!passwordEncoder.matches(request.password(), userEntity.getPasswordHash())) {
            throw new UnauthorizedException("Email və ya şifrə yanlışdır");
        }

        if (!userEntity.getEmployee().getStatus().equals(EmployeeStatus.ACTIVE)) {
            throw new UnauthorizedException("İstifadəçi hesabı aktiv deyil");
        }

        String accessToken = jwtService.generateAccessToken(userEntity);
        String refreshToken = jwtService.generateRefreshToken(userEntity);

        Instant now = Instant.now();
        RefreshTokenEntity refreshTokenEntity = RefreshTokenEntity.builder()
                .tokenId(UUID.randomUUID().toString())
                .tokenHash(jwtService.hashToken(refreshToken))
                .user(userEntity)
                .createdAt(now)
                .expiresAt(now.plus(jwtProperties.refreshToken().expirationDays(), ChronoUnit.DAYS))
                .build();

        refreshTokenRepository.save(refreshTokenEntity);

        return new AuthResponseDto(accessToken, refreshToken);
    }

    @Override
    @Transactional
    public AuthResponseDto refresh(RefreshRequestDto request) {
        String tokenHash = jwtService.hashToken(request.refreshToken());

        RefreshTokenEntity refreshTokenEntity = refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNull(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Refresh token etibarsızdır"));

        if (refreshTokenEntity.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token müddəti bitmişdir");
        }

        UserEntity userEntity = refreshTokenEntity.getUser();
        if (!userEntity.getEmployee().getStatus().equals(EmployeeStatus.ACTIVE)) {
            throw new UnauthorizedException("İstifadəçi hesabı aktiv deyil");
        }

        String newAccessToken = jwtService.generateAccessToken(userEntity);

        return new AuthResponseDto(newAccessToken, request.refreshToken());
    }

    @Override
    @Transactional
    public void logout() {
        refreshTokenRepository.revokeAllActiveTokensByUserId(getAuthCredentials(), Instant.now());
    }

    private String getAuthCredentials() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return !Objects.isNull(auth) ? auth.getName() : "SYSTEM";
    }
}
