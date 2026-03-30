package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {}
