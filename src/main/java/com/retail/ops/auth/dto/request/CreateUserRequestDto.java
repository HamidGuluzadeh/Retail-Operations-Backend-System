package com.retail.ops.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequestDto(@NotBlank(message = "İşçi ID daxil edilməlidir")
                                   String employeeId,
                                   @NotBlank(message = "İstifadəçi adı daxil edilməlidir")
                                   @Size(max = 25, message = "İstifadəçi adı 25 simvoldan çox ola bilməz")
                                   String username,
                                   @NotBlank(message = "Şifrə daxil edilməlidir")
                                   @Size(min = 6, message = "Şifrə ən az 6 simvoldan ibarət ola bilər")
                                   String password) {

}
