package com.shopstack.vendor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/vendor/product-images")
public class VendorImageController {
    private final Path uploadDirectory;
    private final VendorService vendors;
    public VendorImageController(@Value("${shopstack.upload-dir:uploads}") String uploadDirectory, VendorService vendors) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize().resolve("products");
        this.vendors = vendors;
    }

    @PostMapping
    public Map<String, String> upload(Authentication authentication, @RequestParam("file") MultipartFile file) {
        vendors.requireApprovedVendor(authentication.getName());
        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image up to 5 MB");
        }
        String extension = switch (file.getContentType() == null ? "" : file.getContentType().toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG and GIF images are supported");
        };
        try {
            var decoded = ImageIO.read(file.getInputStream());
            if (decoded == null || (long) decoded.getWidth() * decoded.getHeight() > 40_000_000L) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is not a supported image");
            }
            Files.createDirectories(uploadDirectory);
            String filename = UUID.randomUUID() + extension;
            Path target = uploadDirectory.resolve(filename).normalize();
            if (!target.startsWith(uploadDirectory)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image name");
            Files.copy(file.getInputStream(), target);
            return Map.of("imageUrl", "/uploads/products/" + filename);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Image could not be saved");
        }
    }
}
