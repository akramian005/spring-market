package com.market.product;

import com.market.category.CategoryResponse;
import java.math.BigDecimal;

public record ProductResponse(Long id, String name, BigDecimal price, CategoryResponse category) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                CategoryResponse.from(product.getCategory()));
    }
}
