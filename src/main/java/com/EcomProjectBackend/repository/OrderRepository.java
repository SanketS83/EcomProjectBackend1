package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order,Long> {
}
