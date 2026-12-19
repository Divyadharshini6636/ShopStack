package com.shopstack.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateCustomerEnabledRequest(@NotNull Boolean enabled) {}
