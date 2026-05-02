package com.EcomProjectBackend.service;

import com.EcomProjectBackend.dto.PaymentRequestDTO;
import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final EmailService emailService;
    private final InvoiceService invoiceService;
    private final StripeService stripeService;

    public PaymentService(PaymentRepository paymentRepo,
                          OrderRepository orderRepo,
                          ProductRepository productRepo, EmailService emailService, InvoiceService invoiceService, StripeService stripeService) {
        this.paymentRepo = paymentRepo;
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.emailService = emailService;
        this.invoiceService = invoiceService;
        this.stripeService = stripeService;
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
                payment.setPaymentMethod("Card");
                payment.setTransactionRef(session.getPaymentIntent());
                payment.setPaymentDate(LocalDate.now());
                payment.setPaymentTime(LocalDateTime.now());

                Order order = payment.getOrder();
                order.setStatus("CONFIRMED");

                paymentRepo.save(payment);
                orderRepo.save(order);

                //generate pdf
                byte[] pdf = invoiceService.generateInvoice(order);

                //  Send Email (ASYNC )
                emailService.sendInvoiceEmail(
                        order.getCustomer().getEmail(),
                        pdf,
                        order.getId()
                );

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

    @Transactional
    public Payment savePayment(PaymentRequestDTO dto) {

        // 1. Find payment using orderId
        Payment payment = paymentRepo.findByOrder_Id(dto.getOrderId())
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        // 2. Set values
        payment.setPaymentMethod(dto.getPaymentMethod());
        payment.setTransactionRef(dto.getTransactionRef());
        payment.setStatus("PENDING");
        payment.setPaymentTime(LocalDateTime.now());

        // optional
        payment.setGstPercent(dto.getGstPercent());
        payment.setDiscountPercent(dto.getDiscountPercent());
        payment.setTotalAmount(dto.getTotalAmount());
        payment.setNetAmount(dto.getNetAmount());

        // 3. Update order
        Order order = payment.getOrder();
        order.setStatus("CONFIRMED");

        orderRepo.save(order);

        //generate pdf
        byte[] pdf = invoiceService.generateInvoice(order);

        //  Send Email (ASYNC )
        emailService.sendInvoiceEmail(
                order.getCustomer().getEmail(),
                pdf,
                order.getId()
        );

        return paymentRepo.save(payment);
    }

    public Map<String, String> createStripeSession(Long orderId) throws Exception {

        Payment payment = paymentRepo.findByOrder_Id(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        double amount = payment.getNetAmount();

        Session session = stripeService.createCheckoutSession(amount, orderId);

        // save session id
        payment.setTransactionRef(session.getId());
        paymentRepo.save(payment);

        return Map.of("url", session.getUrl());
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