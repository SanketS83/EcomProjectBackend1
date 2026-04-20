package com.EcomProjectBackend.service;

import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;

    public PaymentService(PaymentRepository paymentRepo,
                          OrderRepository orderRepo,
                          ProductRepository productRepo) {
        this.paymentRepo = paymentRepo;
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    @Transactional
    public Object confirmPayment(String sessionId) {

        Payment payment = paymentRepo.findByTransactionRef(sessionId);

        if (payment == null) {
            throw new RuntimeException("Invalid session id");
        }

        try {
            Session session = Session.retrieve(sessionId);

            if ("paid".equals(session.getPaymentStatus())) {

                payment.setStatus("SUCCESS");
                payment.setPaymentTime(LocalDateTime.now());

                Order order = payment.getOrder();
                order.setStatus("CONFIRMED");

                paymentRepo.save(payment);
                orderRepo.save(order);

                return order;

            } else {
                handleFailure(payment);
                throw new RuntimeException("Payment not completed");
            }

        } catch (Exception e) {
            handleFailure(payment);
            throw new RuntimeException("Payment verification failed");
        }
    }

    private void handleFailure(Payment payment) {

        payment.setStatus("FAILED");

        Order order = payment.getOrder();
        order.setStatus("CANCELLED");

        // restore stock
        for (OrderItem item : order.getItems()) {
            Product p = productRepo.findById(item.getProductId()).get();
            p.setStock(p.getStock() + item.getQuantity());
            productRepo.save(p);
        }

        paymentRepo.save(payment);
        orderRepo.save(order);
    }
}