package com.EcomProjectBackend.service;


import com.EcomProjectBackend.entity.ProductSpecification;
import com.EcomProjectBackend.repository.ProductSpecificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductSpecificationService {
    private final ProductSpecificationRepository repo;

    public ProductSpecificationService(ProductSpecificationRepository repo) {
        this.repo = repo;
    }

    public List<ProductSpecification> findByProductId(Long productId) {
        return repo.findByProduct_Id(productId);
    }

    public ProductSpecification findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RuntimeException("Specification not found"));
    }

    public ProductSpecification create(ProductSpecification s) {
        return repo.save(s);
    }

    public ProductSpecification update(Long id, ProductSpecification incoming) {
        ProductSpecification exist = findById(id);
        exist.setName(incoming.getName());
        exist.setValue(incoming.getValue());
        // product association may be passed in incoming if necessary
        return repo.save(exist);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
}
