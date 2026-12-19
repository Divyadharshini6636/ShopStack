package com.shopstack.order;

import jakarta.validation.constraints.NotBlank;

public record UpdateFulfillmentRequest(@NotBlank String status) {}
