package com.retail.ops.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUsernameRequestDto(@NotBlank(message = "İstifadəçi adı boş ola bilməz")
                                       @Size(min = 3, max = 25, message = "İstifadəçi adı ən azı 3, ən çox 25 simvol olmalıdır")
                                       String username) {

}
