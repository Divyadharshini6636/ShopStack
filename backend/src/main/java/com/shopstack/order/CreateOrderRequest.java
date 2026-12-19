package com.shopstack.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateOrderRequest(
    @NotBlank @Size(min = 2, max = 120) String fullName,
    @NotBlank @Pattern(regexp = "^[+0-9() .-]{7,24}$", message = "must be a valid phone number") String phone,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 300) String address,
    @NotBlank @Size(max = 100) String city,
    @NotBlank @Size(max = 100) String state,
    @NotBlank @Size(max = 20) String pincode,
    @NotEmpty @Size(max = 100) List<@Valid OrderLineRequest> items
) {
    public record OrderLineRequest(
        @jakarta.validation.constraints.NotNull Long productId,
        @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(99) int quantity
    ) {}
}
