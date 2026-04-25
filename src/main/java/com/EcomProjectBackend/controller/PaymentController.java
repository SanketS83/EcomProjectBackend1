package com.EcomProjectBackend.controller;


import com.EcomProjectBackend.dto.PaymentRequestDTO;
import com.EcomProjectBackend.entity.Payment;
import com.EcomProjectBackend.repository.PaymentRepository;
import com.EcomProjectBackend.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {
    private final PaymentService service;
    private final PaymentRepository paymentRepo;

    public PaymentController(PaymentService service, PaymentRepository paymentRepo){
        this.service = service;
        this.paymentRepo = paymentRepo;
    }

    @PostMapping
    public ResponseEntity<Payment> makePayment(@RequestBody PaymentRequestDTO dto) {
        return ResponseEntity.ok(service.savePayment(dto));
    }

    @GetMapping("/confirm")
    public Object confirm(@RequestParam String sessionId) {
        return service.confirmPayment(sessionId);
    }

    @PostMapping("/create-session/{orderId}")
    public Map<String, String> createSession(@PathVariable Long orderId) throws Exception {
        return service.createStripeSession(orderId);
    }

//    @PostMapping
//    public ResponseEntity<Payment> makePayment(@RequestBody PaymentRequestDTO dto){
//        Payment p = new Payment();
//        p.setPaymentDate(dto.getPaymentDate() != null ? dto.getPaymentDate() : LocalDate.now());
//        p.setPaymentMethod(dto.getPaymentMethod());
//        p.setGstPercent(dto.getGstPercent());
//        p.setDiscountPercent(dto.getDiscountPercent());
//        p.setTotalAmount(dto.getTotalAmount());
//        p.setNetAmount(dto.getNetAmount());
//        p.setTransactionRef(dto.getTransactionRef());
//        Payment saved = service.recordPayment(p, dto.getOrderId());
//        return ResponseEntity.ok(saved);
//    }
}

