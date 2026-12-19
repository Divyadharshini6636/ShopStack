package com.shopstack.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;

public final class ProductSpecifications {
    private ProductSpecifications() {}

    public static Specification<Product> filters(String query, String category,
                                                  BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.isTrue(root.get("active")));

            if (query != null && !query.isBlank()) {
                String term = query.trim().toLowerCase().replace("\\", "\\\\")
                    .replace("%", "\\%").replace("_", "\\_");
                String pattern = "%" + term + "%";
                predicates.add(builder.or(
                    builder.like(builder.lower(root.get("name")), pattern, '\\'),
                    builder.like(builder.lower(root.get("brand")), pattern, '\\'),
                    builder.like(builder.lower(root.get("category")), pattern, '\\'),
                    builder.like(builder.lower(root.get("description")), pattern, '\\')
                ));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(builder.equal(builder.lower(root.get("category")), category.trim().toLowerCase()));
            }
            if (minPrice != null) predicates.add(builder.greaterThanOrEqualTo(root.get("price"), minPrice));
            if (maxPrice != null) predicates.add(builder.lessThanOrEqualTo(root.get("price"), maxPrice));

            criteriaQuery.orderBy(builder.desc(root.get("createdAt")), builder.desc(root.get("id")));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
