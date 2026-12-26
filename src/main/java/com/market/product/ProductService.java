package com.market.product;

import com.market.category.Category;
import com.market.category.CategoryRepository;
import com.market.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Категория с id " + request.categoryId() + " не найдена"));
        Product product = productRepository.save(new Product(request.name(), request.price(), category));
        return ProductResponse.from(product);
    }
}
