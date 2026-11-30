package com.retail.ops.auth.controller;

import com.retail.ops.auth.dto.request.ChangePasswordRequestDto;
import com.retail.ops.auth.dto.request.CreateUserRequestDto;
import com.retail.ops.auth.dto.request.ResetPasswordRequestDto;
import com.retail.ops.auth.dto.request.UpdateUsernameRequestDto;
import com.retail.ops.auth.dto.response.UserResponseDto;
import com.retail.ops.auth.service.UserService;
import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "User Controller", description = "Sistem istifadəçi hesablarının yaradılması, sorğulanması və şifrə idarəetməsi")
public class UserController {
    UserService userService;

    @GetMapping("/store/{storeId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mağaza ID-sinə görə istifadəçilər",
            description = "Göstərilən mağazaya aid sistem istifadəçilərini rol və status filtrləri ilə səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<UserResponseDto>>> getUsersByStoreId(@PathVariable String storeId,
                                                                               @RequestParam(required = false) EmployeeRole role,
                                                                               @RequestParam(required = false) EmployeeStatus status,
                                                                               @PageableDefault(size = 20) Pageable pageable) {
        Page<UserResponseDto> response = userService.getUsersByStoreId(storeId, role, status, pageable);
        SuccessDto<Page<UserResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/code/{storeCode}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mağaza koduna görə istifadəçilər",
            description = "Göstərilən mağaza koduna aid sistem istifadəçilərini rol və status filtrləri ilə səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<UserResponseDto>>> getUsersByStoreCode(@PathVariable String storeCode,
                                                                                 @RequestParam(required = false) EmployeeRole role,
                                                                                 @RequestParam(required = false) EmployeeStatus status,
                                                                                 @PageableDefault(size = 20) Pageable pageable) {
        Page<UserResponseDto> response = userService.getUsersByStoreCode(storeCode, role, status, pageable);
        SuccessDto<Page<UserResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "ID-yə görə istifadəçi", description = "İstifadəçi ID-sinə görə sistem hesabının detallarını qaytarır.")
    public ResponseEntity<SuccessDto<UserResponseDto>> getUserById(@PathVariable String userId) {
        UserResponseDto response = userService.getUserById(userId);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/me")
    @Operation(summary = "Cari istifadəçi profili", description = "Autentifikasiya olunmuş istifadəçinin öz hesab və işçi məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<UserResponseDto>> getMe() {
        UserResponseDto response = userService.getMe();
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Yeni istifadəçi hesabı yarat", description = "Mövcud ACTIVE statuslu işçi üçün sistem giriş hesabı yaradır.")
    public ResponseEntity<SuccessDto<UserResponseDto>> createUser(@RequestBody @Valid CreateUserRequestDto request) {
        UserResponseDto response = userService.createUser(request);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{userId}/username")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "İstifadəçi adını yenilə", description = "İstifadəçinin login adını dəyişir və mövcud aktiv sessiyaları ləğv edir.")
    public ResponseEntity<SuccessDto<UserResponseDto>> updateUsername(@PathVariable String userId,
                                                                      @RequestBody @Valid UpdateUsernameRequestDto request) {
        UserResponseDto response = userService.updateUsername(userId, request);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/me/password")
    @Operation(summary = "Cari şifrəni dəyiş", description = "İstifadəçinin öz cari şifrəsini təsdiqləyərək yeni şifrə təyin etməsi və bütün sessiyalarının ləğvi.")
    public ResponseEntity<Void> changePassword(@RequestBody @Valid ChangePasswordRequestDto request) {
        userService.changePassword(request);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{userId}/password")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "İstifadəçi şifrəsini sıfırla",
            description = "Səlahiyyətli idarəçi tərəfindən digər istifadəçinin şifrəsinin sıfırlanması və aktiv sessiyalarının ləğvi.")
    public ResponseEntity<Void> resetPassword(@PathVariable String userId, @RequestBody @Valid ResetPasswordRequestDto request) {
        userService.resetPassword(userId, request);
        return ResponseEntity.ok().build();
    }
}
