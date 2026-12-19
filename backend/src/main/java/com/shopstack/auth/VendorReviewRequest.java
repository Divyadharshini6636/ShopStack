package com.shopstack.auth;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VendorReviewRequest(@NotNull VendorApplicationStatus status, @Size(max=500) String note) {}
