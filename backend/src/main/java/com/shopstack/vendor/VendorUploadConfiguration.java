package com.shopstack.vendor;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class VendorUploadConfiguration implements WebMvcConfigurer {
    private final String uploadDirectory;
    public VendorUploadConfiguration(@Value("${shopstack.upload-dir:uploads}") String uploadDirectory) { this.uploadDirectory = uploadDirectory; }
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(uploadDirectory).toAbsolutePath().normalize().resolve("products").toUri().toString();
        registry.addResourceHandler("/uploads/products/**").addResourceLocations(location);
    }
}
