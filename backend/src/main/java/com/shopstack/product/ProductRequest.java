package com.shopstack.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
    @NotBlank @Size(max = 160) String name,
    @NotBlank @Size(max = 80) String category,
    @NotBlank @Size(max = 120) String brand,
    @NotBlank @Size(max = 2000) String description,
    @NotBlank @Size(max = 1000) String imageUrl,
    @NotNull @DecimalMin(value = "0.01") BigDecimal price,
    @PositiveOrZero int stockQuantity,
    @NotBlank @Size(max = 160) String vendorName,
    @NotBlank @Size(max = 500) String vendorDetails,
    Boolean active
) {
    public ProductRequest(String name, String category, String brand, String description, String imageUrl,
                          BigDecimal price, int stockQuantity, String vendorName, String vendorDetails) {
        this(name, category, brand, description, imageUrl, price, stockQuantity, vendorName, vendorDetails, null);
    }
}
