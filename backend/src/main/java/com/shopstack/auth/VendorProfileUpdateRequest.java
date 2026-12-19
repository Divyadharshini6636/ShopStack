package com.shopstack.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VendorProfileUpdateRequest(@NotBlank @Size(min=2,max=160) String businessName,
    @NotBlank @Size(max=80) String businessType,
    @NotBlank @Pattern(regexp="[+0-9() .-]{7,32}") String contactPhone,
    @NotBlank @Size(min=5,max=500) String businessAddress,
    @Size(max=2000) String businessDescription,
    @Size(max=1000) String logoUrl) {}
