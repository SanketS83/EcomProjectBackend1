package com.EcomProjectBackend.controller;

import com.EcomProjectBackend.dto.ProductDTO;
import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CompanyRepository companyRepository;

    public ProductController(ProductRepository productRepository, CategoryRepository categoryRepository, CompanyRepository companyRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.companyRepository = companyRepository;
    }

    @GetMapping
    public ResponseEntity<List<Product>> all() {
        List<Product> all = productRepository.findAll();
        return ResponseEntity.ok(all);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> get(@PathVariable Long id) {
        return productRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody ProductDTO dto) {
        try {
            Product product = new Product();
            product.setName(dto.getName());
            product.setDescription(dto.getDescription());
            product.setPrice(dto.getPrice());
            product.setStock(dto.getStock());
            product.setUsedFor(dto.getUsedFor());
            product.setAvailable(dto.getAvailable() != null ? dto.getAvailable() : true);

            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new RuntimeException("Category not found"));
            product.setCategory(category);

            Company company = companyRepository.findById(dto.getCompanyId())
                    .orElseThrow(() -> new RuntimeException("Company not found"));
            product.setCompany(company);

            // Image
//            if (dto.getImageBase64() != null && !dto.getImageBase64().isEmpty()) {
//                ProductImage img = new ProductImage();
//                img.setImageUrl(dto.getImageBase64());
//                img.setProduct(product);
//                img.setPrimary(true);
//                product.getImages().add(img);
//            }

            if (dto.getImageBase64() != null) {
                boolean first = true;
                for (String imgStr : dto.getImageBase64()) {
                    ProductImage img = new ProductImage();
                    img.setImageUrl(imgStr);
                    img.setProduct(product);
                    img.setPrimary(first); // first image = primary
                    product.getImages().add(img);
                    first = false;
                }
            }

            // Specifications
            if (dto.getSpecifications() != null) {
                for (ProductDTO.SpecificationDTO s : dto.getSpecifications()) {
                    ProductSpecification spec = new ProductSpecification();
                    spec.setName(s.getName());
                    spec.setValue(s.getValue());
                    spec.setProduct(product);
                    product.getSpecifications().add(spec);
                }
            }

            Product saved = productRepository.save(product);
            // refresh relationships (if needed) and return saved entity (Jackson will now serialize safely)
            return ResponseEntity.ok(saved);
        } catch (Exception ex) {
            // return JSON error so Angular doesn't fail parsing with HTML
            Map<String,String> err = new HashMap<>();
            err.put("error", ex.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody ProductDTO dto) {
        try {
            return productRepository.findById(id).map(existing -> {

                // ✅ Basic fields
                existing.setName(dto.getName());
                existing.setDescription(dto.getDescription());
                existing.setPrice(dto.getPrice());
                existing.setStock(dto.getStock());
                existing.setUsedFor(dto.getUsedFor());
                existing.setAvailable(dto.getAvailable() != null ? dto.getAvailable() : existing.getAvailable());

                // ✅ Update Category (if changed)
                if (dto.getCategoryId() != null) {
                    Category category = categoryRepository.findById(dto.getCategoryId())
                            .orElseThrow(() -> new RuntimeException("Category not found"));
                    existing.setCategory(category);
                }

                // ✅ Update Company (if changed)
                if (dto.getCompanyId() != null) {
                    Company company = companyRepository.findById(dto.getCompanyId())
                            .orElseThrow(() -> new RuntimeException("Company not found"));
                    existing.setCompany(company);
                }

                // ✅ Replace existing images (only if new image provided)
                if (dto.getImageBase64() != null && !dto.getImageBase64().isEmpty()) {
                    existing.getImages().clear(); // remove old images
//                    ProductImage newImg = new ProductImage();
//                    newImg.setImageUrl(dto.getImageBase64());
//                    newImg.setProduct(existing);
//                    newImg.setPrimary(true);
//                    existing.getImages().add(newImg);
                    boolean first = true;
                    for (String imgStr : dto.getImageBase64()) {
                        ProductImage img = new ProductImage();
                        img.setImageUrl(imgStr);
                        img.setProduct(existing);
                        img.setPrimary(first);
                        existing.getImages().add(img);
                        first = false;
                    }
                }

                // ✅ Replace specifications (if new list provided)
                if (dto.getSpecifications() != null) {
                    existing.getSpecifications().clear();
                    for (ProductDTO.SpecificationDTO s : dto.getSpecifications()) {
                        ProductSpecification spec = new ProductSpecification();
                        spec.setName(s.getName());
                        spec.setValue(s.getValue());
                        spec.setProduct(existing);
                        existing.getSpecifications().add(spec);
                    }
                }

                Product updated = productRepository.save(existing);
                return ResponseEntity.ok(updated);

            }).orElse(ResponseEntity.notFound().build());
        } catch (Exception ex) {
            Map<String, String> err = new HashMap<>();
            err.put("error", ex.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}
