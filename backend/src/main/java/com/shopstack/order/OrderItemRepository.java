package com.shopstack.order;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findAllByVendorProfileIdOrderByIdDesc(Long vendorProfileId);
    Optional<OrderItem> findByIdAndVendorProfileId(Long id, Long vendorProfileId);
    boolean existsByProductId(Long productId);
}
