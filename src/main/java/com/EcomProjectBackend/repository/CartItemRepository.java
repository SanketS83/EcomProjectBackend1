package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCustomer_Id(Long customerId);
    void deleteByCustomerId(Long customerId);
}
