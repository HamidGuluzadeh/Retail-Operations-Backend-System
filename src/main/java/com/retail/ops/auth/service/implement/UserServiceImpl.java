package com.retail.ops.auth.service.implement;

import com.retail.ops.auth.dto.request.ChangePasswordRequestDto;
import com.retail.ops.auth.dto.request.CreateUserRequestDto;
import com.retail.ops.auth.dto.request.ResetPasswordRequestDto;
import com.retail.ops.auth.dto.request.UpdateUsernameRequestDto;
import com.retail.ops.auth.dto.response.UserResponseDto;
import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.mapper.UserMapper;
import com.retail.ops.auth.repository.RefreshTokenRepository;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.auth.service.UserService;
import com.retail.ops.common.exception.*;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.staff.repository.EmployeeRepository;
import com.retail.ops.staff.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserServiceImpl implements UserService {
    UserRepository userRepository;
    EmployeeRepository employeeRepository;
    StoreRepository storeRepository;
    RefreshTokenRepository refreshTokenRepository;
    PasswordEncoder passwordEncoder;
    UserMapper userMapper;

    @Override
    public Page<UserResponseDto> getUsersByStoreId(String storeId, EmployeeRole role, EmployeeStatus status, Pageable pageable) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }

        UserEntity currentUser = getCurrentAuthenticatedUser();
        validateStoreAccess(currentUser, storeId);

        return userRepository.findAllByStoreIdAndFilters(storeId, role, status, pageable)
                .map(userMapper::mapEntityToResponse);
    }

    @Override
    public Page<UserResponseDto> getUsersByStoreCode(String storeCode, EmployeeRole role, EmployeeStatus status, Pageable pageable) {
        StoreEntity storeEntity = storeRepository.findByCode(storeCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza " + storeCode + " tapılmadı"));

        UserEntity currentUser = getCurrentAuthenticatedUser();
        validateStoreAccess(currentUser, storeEntity.getId());

        return userRepository.findAllByStoreIdAndFilters(storeEntity.getId(), role, status, pageable)
                .map(userMapper::mapEntityToResponse);
    }

    @Override
    public UserResponseDto getUserById(String userId) {
        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("İstifadəçi tapılmadı"));

        UserEntity currentUser = getCurrentAuthenticatedUser();
        validateStoreAccess(currentUser, userEntity.getEmployee().getStore().getId());

        return userMapper.mapEntityToResponse(userEntity);
    }

    @Override
    public UserResponseDto getMe() {
        UserEntity userEntity = getCurrentAuthenticatedUser();
        return userMapper.mapEntityToResponse(userEntity);
    }

    @Override
    @Transactional
    public UserResponseDto createUser(CreateUserRequestDto request) {
        if (userRepository.existsByUsername(request.username().trim().toLowerCase())) {
            throw new ResourceAlreadyExistsException("Bu istifadəçi adı artıq mövcuddur");
        }

        if (userRepository.existsByEmployeeId(request.employeeId())) {
            throw new ConflictException("Bu işçinin artıq sistem hesabı mövcuddur");
        }

        EmployeeEntity employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("İşçi tapılmadı"));

        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new BadRequestException("Yalnız aktiv statuslu işçilər üçün hesab yaradıla bilər");
        }

        if (employee.getStore().getStatus() != StoreStatus.ACTIVE) {
            throw new BadRequestException("Mağaza aktiv statusunda olmadığı üçün hesab yaradıla bilməz");
        }

        UserEntity currentUser = getCurrentAuthenticatedUser();
        validateStoreAccess(currentUser, employee.getStore().getId());
        validateRoleHierarchy(currentUser, employee.getRole());

        UserEntity userEntity = UserEntity.builder()
                .employee(employee)
                .username(request.username().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .createdAt(Instant.now())
                .createdBy(currentUser.getId())
                .build();

        UserEntity savedUser = userRepository.save(userEntity);
        return userMapper.mapEntityToResponse(savedUser);
    }

    @Override
    @Transactional
    public UserResponseDto updateUsername(String userId, UpdateUsernameRequestDto request) {
        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("İstifadəçi tapılmadı"));

        if (userEntity.getEmployee().getStatus() == EmployeeStatus.TERMINATED) {
            throw new BadRequestException("İşdən çıxarılmış istifadəçinin məlumatları yenilənə bilməz");
        }

        UserEntity currentUser = getCurrentAuthenticatedUser();
        validateStoreAccess(currentUser, userEntity.getEmployee().getStore().getId());
        validateRoleHierarchy(currentUser, userEntity.getEmployee().getRole());

        if (userEntity.getUsername().equals(request.username().trim().toLowerCase())) {
            throw new ConflictException("Yeni istifadəçi adı cari istifadəçi adı ilə eynidir");
        }

        if (userRepository.existsByUsernameAndIdNot(request.username().trim().toLowerCase(), userId)) {
            throw new ConflictException("Bu istifadəçi adı artıq başqa istifadəçi tərəfindən istifadə olunur");
        }

        userEntity.setUsername(request.username().trim().toLowerCase());
        userEntity.setUpdatedAt(Instant.now());
        userEntity.setUpdatedBy(getCurrentAuthenticatedUser().getId());

        refreshTokenRepository.revokeAllActiveTokensByUserId(userEntity.getId(), Instant.now());

        return userMapper.mapEntityToResponse(userEntity);
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequestDto request) {
        UserEntity userEntity = getCurrentAuthenticatedUser();

        if (userEntity.getEmployee().getStatus() != EmployeeStatus.ACTIVE) {
            throw new BadRequestException("Aktiv olmayan istifadəçi şifrə dəyişə bilməz");
        }

        if (!passwordEncoder.matches(request.oldPassword(), userEntity.getPasswordHash())) {
            throw new BadRequestException("Cari şifrə yanlışdır");
        }

        if (passwordEncoder.matches(request.newPassword(), userEntity.getPasswordHash())) {
            throw new BadRequestException("Yeni şifrə əvvəlki şifrə ilə eyni ola bilməz");
        }

        userEntity.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userEntity.setUpdatedAt(Instant.now());
        userEntity.setUpdatedBy(userEntity.getId());
        userRepository.saveAndFlush(userEntity);

        refreshTokenRepository.revokeAllActiveTokensByUserId(userEntity.getId(), Instant.now());
    }

    @Override
    @Transactional
    public void resetPassword(String userId, ResetPasswordRequestDto request) {
        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("İstifadəçi tapılmadı"));

        UserEntity currentUser = getCurrentAuthenticatedUser();

        if (currentUser.getId().equals(userEntity.getId())) {
            throw new BadRequestException("Öz şifrənizi yeniləmək üçün şifrə dəyişmə funksiyasından istifadə edin");
        }

        if (userEntity.getEmployee().getStatus() == EmployeeStatus.TERMINATED) {
            throw new BadRequestException("İşdən çıxarılmış istifadəçinin şifrəsi sıfırlana bilməz");
        }

        validateStoreAccess(currentUser, userEntity.getEmployee().getStore().getId());
        validateRoleHierarchy(currentUser, userEntity.getEmployee().getRole());

        userEntity.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userEntity.setUpdatedAt(Instant.now());
        userEntity.setUpdatedBy(getCurrentAuthenticatedUser().getId());

        refreshTokenRepository.revokeAllActiveTokensByUserId(userEntity.getId(), Instant.now());
    }

    private UserEntity getCurrentAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userId = !Objects.isNull(auth) ? auth.getName() : "SYSTEM";

        return userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Autentifikasiya olunmuş istifadəçi tapılmadı"));
    }

    private void validateStoreAccess(UserEntity currentUser, String targetStoreId) {
        EmployeeRole currentRole = currentUser.getEmployee().getRole();
        if (currentRole.equals(EmployeeRole.HQ_ADMIN)) {
            return;
        }

        String currentStoreId = currentUser.getEmployee().getStore().getId();
        if (!currentStoreId.equals(targetStoreId)) {
            throw new UnauthorizedException("Digər mağazanın məlumatlarına giriş icazəniz yoxdur");
        }
    }

    private void validateRoleHierarchy(UserEntity currentUser, EmployeeRole targetRole) {
        EmployeeRole currentRole = currentUser.getEmployee().getRole();
        if (currentRole == EmployeeRole.HQ_ADMIN) {
            return;
        }

        if (currentRole == EmployeeRole.STORE_MANAGER
                && (targetRole == EmployeeRole.STORE_STAFF || targetRole == EmployeeRole.CASHIER)) {
            return;
        }

        throw new UnauthorizedException("Bu rol üzərində əməliyyat aparmaq icazəniz yoxdur");
    }
}
