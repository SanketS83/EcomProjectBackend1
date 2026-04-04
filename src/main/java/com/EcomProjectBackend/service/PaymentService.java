package com.EcomProjectBackend.service;



import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;

    public PaymentService(PaymentRepository paymentRepo, OrderRepository orderRepo){
        this.paymentRepo = paymentRepo;
        this.orderRepo = orderRepo;
    }

    @Transactional
    public Payment recordPayment(Payment payment, Long orderId) {
        Order order = orderRepo.findById(orderId).orElseThrow(() -> new RuntimeException("Order not found"));
        payment.setOrder(order);
        Payment saved = paymentRepo.save(payment);

        order.setStatus("IN_PROCESS");
        orderRepo.save(order);

        return saved;
    }
}

