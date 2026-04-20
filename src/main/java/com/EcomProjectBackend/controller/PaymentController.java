package com.EcomProjectBackend.controller;


import com.EcomProjectBackend.dto.PaymentRequestDTO;
import com.EcomProjectBackend.entity.Payment;
import com.EcomProjectBackend.repository.PaymentRepository;
import com.EcomProjectBackend.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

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

    @GetMapping("/confirm")
    public Object confirm(@RequestParam String sessionId) {
        return service.confirmPayment(sessionId);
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

