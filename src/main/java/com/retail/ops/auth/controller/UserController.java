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
public class UserController {
    UserService userService;

    @GetMapping("/store/{storeId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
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
    public ResponseEntity<SuccessDto<UserResponseDto>> getUserById(@PathVariable String userId) {
        UserResponseDto response = userService.getUserById(userId);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/me")
    public ResponseEntity<SuccessDto<UserResponseDto>> getMe() {
        UserResponseDto response = userService.getMe();
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    public ResponseEntity<SuccessDto<UserResponseDto>> createUser(@RequestBody @Valid CreateUserRequestDto request) {
        UserResponseDto response = userService.createUser(request);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{userId}/username")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    public ResponseEntity<SuccessDto<UserResponseDto>> updateUsername(@PathVariable String userId,
                                                                      @RequestBody @Valid UpdateUsernameRequestDto request) {
        UserResponseDto response = userService.updateUsername(userId, request);
        SuccessDto<UserResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/me/password")
    public ResponseEntity<Void> changePassword(@RequestBody @Valid ChangePasswordRequestDto request) {
        userService.changePassword(request);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{userId}/password")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    public ResponseEntity<Void> resetPassword(@PathVariable String userId, @RequestBody @Valid ResetPasswordRequestDto request) {
        userService.resetPassword(userId, request);
        return ResponseEntity.ok().build();
    }
}
