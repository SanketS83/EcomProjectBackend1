package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order,Long> {
    List<Order> findByCustomer_Id(Long customerId);
    @Query("SELECT DISTINCT o.shipping.city FROM Order o")
    List<String> findDistinctCities();
}
