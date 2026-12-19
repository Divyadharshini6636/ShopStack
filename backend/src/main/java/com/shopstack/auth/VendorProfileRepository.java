package com.shopstack.auth;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendorProfileRepository extends JpaRepository<VendorProfile, Long> {
    Optional<VendorProfile> findByUser_Id(Long userId);
    Optional<VendorProfile> findByUser_EmailIgnoreCase(String email);
    List<VendorProfile> findAllByStatusOrderByIdAsc(VendorApplicationStatus status);
    long countByStatus(VendorApplicationStatus status);
}
