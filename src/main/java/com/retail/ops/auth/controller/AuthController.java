package com.retail.ops.auth.controller;

import com.retail.ops.auth.dto.request.LoginRequestDto;
import com.retail.ops.auth.dto.request.RefreshRequestDto;
import com.retail.ops.auth.dto.response.AuthResponseDto;
import com.retail.ops.auth.service.AuthService;
import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Auth Controller", description = "Sistemə giriş, token yeniləmə və çıxış əməliyyatları")
public class AuthController {
    AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Sistemə giriş (Login)",
            description = "İstifadəçi adı və şifrə ilə autentifikasiya edərək Access və Refresh token qaytarır.")
    public ResponseEntity<SuccessDto<AuthResponseDto>> login(@RequestBody @Valid LoginRequestDto loginRequestDto) {
        AuthResponseDto response = authService.login(loginRequestDto);
        SuccessDto<AuthResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Access token yeniləmə", description = "Aktiv Refresh token vasitəsilə yeni Access token generasiya edir.")
    public ResponseEntity<SuccessDto<AuthResponseDto>> refresh(@RequestBody @Valid RefreshRequestDto refreshRequestDto) {
        AuthResponseDto response = authService.refresh(refreshRequestDto);
        SuccessDto<AuthResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PostMapping("/logout")
    @Operation(summary = "Sistemdən çıxış (Logout)", description = "Cari istifadəçinin bütün aktiv Refresh token sessiyalarını ləğv edir.")
    public ResponseEntity<Void> logout() {
        authService.logout();
        return ResponseEntity.noContent().build();
    }
}
