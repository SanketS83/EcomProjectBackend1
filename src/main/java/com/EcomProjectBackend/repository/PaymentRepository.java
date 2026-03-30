package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment,Long> {
}
