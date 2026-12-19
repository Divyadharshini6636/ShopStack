package com.shopstack.product;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import com.shopstack.order.OrderItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository products;
    private final OrderItemRepository orderItems;

    public ProductController(ProductRepository products, OrderItemRepository orderItems) { this.products = products; this.orderItems = orderItems; }

    @GetMapping
    public List<Product> list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice
    ) {
        if (minPrice != null && minPrice.signum() < 0 || maxPrice != null && maxPrice.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Price filters cannot be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minPrice must be less than or equal to maxPrice");
        }
        return products.findAll(ProductSpecifications.filters(blankToNull(q), blankToNull(category), minPrice, maxPrice));
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        Product product = find(id);
        if (!product.isActive()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        return product;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody ProductRequest request) {
        return products.save(from(request));
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        Product existing = find(id);
        existing.update(request);
        return products.save(existing);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Product product = find(id);
        if (orderItems.existsByProductId(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Products in existing orders cannot be deleted; set their stock to zero instead");
        products.delete(product);
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return products.findAll(ProductSpecifications.filters(null, null, null, null)).stream().map(Product::getCategory).distinct().sorted().toList();
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private Product from(ProductRequest r) {
        return new Product(r.name(), r.category(), r.brand(), r.description(), r.imageUrl(), r.price(),
            r.stockQuantity(), r.vendorName(), r.vendorDetails(), false);
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
