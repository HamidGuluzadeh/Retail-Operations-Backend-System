package com.retail.ops.supply.dto.request;

import jakarta.validation.constraints.*;

public record CreateSupplierRequestDto(@NotBlank(message = "Tədarükçü kodu boş ola bilməz")
                                       @Size(max = 32, message = "Tədarükçü kodu maksimum 32 simvol ola bilər")
                                       String code,
                                       @NotBlank(message = "Tədarükçü adı boş ola bilməz")
                                       @Size(max = 100, message = "Tədarükçü adı maksimum 100 simvol ola bilər")
                                       String name,
                                       @Size(max = 32, message = "VÖEN maksimum 32 simvol ola bilər")
                                       String taxId,
                                       @Size(max = 50, message = "Əlaqədar şəxs adı maksimum 50 simvol ola bilər")
                                       String contactPerson,
                                       @Size(max = 20, message = "Telefon nömrəsi maksimum 20 simvol ola bilər")
                                       String phone,
                                       @Email(message = "Düzgün e-poçt ünvanı daxil edin")
                                       @Size(max = 50, message = "E-poçt ünvanı maksimum 50 simvol ola bilər")
                                       String email,
                                       String address,
                                       @Min(value = 0, message = "Ödəniş müddəti mənfi ola bilməz")
                                       Integer paymentTermsDays,
                                       @Min(value = 1, message = "Çatdırılma müddəti ən azı 1 gün olmalıdır")
                                       Integer leadTimeDays,
                                       String notes) {

}
