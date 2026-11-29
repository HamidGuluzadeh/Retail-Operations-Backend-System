package com.retail.ops.auth.service;

import com.retail.ops.auth.dto.request.ChangePasswordRequestDto;
import com.retail.ops.auth.dto.request.CreateUserRequestDto;
import com.retail.ops.auth.dto.request.ResetPasswordRequestDto;
import com.retail.ops.auth.dto.request.UpdateUsernameRequestDto;
import com.retail.ops.auth.dto.response.UserResponseDto;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    Page<UserResponseDto> getUsersByStoreId(String storeId, EmployeeRole role, EmployeeStatus status, Pageable pageable);

    Page<UserResponseDto> getUsersByStoreCode(String storeCode, EmployeeRole role, EmployeeStatus status, Pageable pageable);

    UserResponseDto getUserById(String userId);

    UserResponseDto getMe();

    UserResponseDto createUser(CreateUserRequestDto request);

    UserResponseDto updateUsername(String userId, UpdateUsernameRequestDto request);

    void changePassword(ChangePasswordRequestDto request);

    void resetPassword(String userId, ResetPasswordRequestDto request);

}
