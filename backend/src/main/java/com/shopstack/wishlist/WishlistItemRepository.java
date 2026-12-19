package com.shopstack.wishlist;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {
    @Query("select w from WishlistItem w join fetch w.product where w.customer.id = :customerId order by w.createdAt desc")
    List<WishlistItem> findAllForCustomer(@Param("customerId") Long customerId);

    Optional<WishlistItem> findByCustomer_IdAndProduct_Id(Long customerId, Long productId);
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO wishlist_items (customer_id, product_id) VALUES (:customerId, :productId) ON CONFLICT (customer_id, product_id) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("customerId") Long customerId, @Param("productId") Long productId);
    boolean existsByCustomer_IdAndProduct_Id(Long customerId, Long productId);
    @Modifying
    @Transactional
    @Query("delete from WishlistItem w where w.customer.id = :customerId and w.product.id = :productId")
    int deleteForCustomerAndProduct(@Param("customerId") Long customerId, @Param("productId") Long productId);
}
