package com.EcomProjectBackend.controller;


import com.EcomProjectBackend.entity.ProductSpecification;
import com.EcomProjectBackend.service.ProductSpecificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/specifications")
@CrossOrigin(origins = "*")
public class SpecificationController {
    private final ProductSpecificationService service;

    public SpecificationController(ProductSpecificationService service) { this.service = service; }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductSpecification>> byProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(service.findByProductId(productId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductSpecification> get(@PathVariable Long id) { return ResponseEntity.ok(service.findById(id)); }

    @PostMapping
    public ResponseEntity<ProductSpecification> create(@RequestBody ProductSpecification s) { return ResponseEntity.ok(service.create(s)); }

    @PutMapping("/{id}")
    public ResponseEntity<ProductSpecification> update(@PathVariable Long id, @RequestBody ProductSpecification s) {
        return ResponseEntity.ok(service.update(id, s));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.ok().build(); }
}
