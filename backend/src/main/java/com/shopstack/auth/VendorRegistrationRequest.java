package com.shopstack.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VendorRegistrationRequest(
    @NotBlank @Size(min=2, max=120) String fullName,
    @NotBlank @Email @Size(max=254) String email,
    @NotBlank @Size(min=12, max=72) String password,
    @NotBlank @Size(min=2, max=160) String businessName,
    @NotBlank @Size(max=80) String businessType,
    @NotBlank @Pattern(regexp="[+0-9() .-]{7,32}") String contactPhone,
    @NotBlank @Size(min=5, max=500) String businessAddress
) {}
