package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order,Long> {
    List<Order> findByCustomer_Id(Long customerId);
    @Query("SELECT DISTINCT o.shipping.city FROM Order o")
    List<String> findDistinctCities();

    List<Order> findByOrderDateBetween(LocalDateTime from, LocalDateTime to);

    List<Order> findByShippingCityIgnoreCase(String city);

    List<Order> findByOrderDateBetweenAndShippingCityIgnoreCase(
            LocalDateTime from,
            LocalDateTime to,
            String city
    );
}
