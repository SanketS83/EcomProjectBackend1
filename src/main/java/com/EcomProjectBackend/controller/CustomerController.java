package com.EcomProjectBackend.controller;

import com.EcomProjectBackend.entity.Customer;
import com.EcomProjectBackend.repository.CustomerRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = "*")
public class CustomerController {

    private final CustomerRepository customerRepository;

    public CustomerController(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    //  Register
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Customer customer) {
        if (customerRepository.findByEmail(customer.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Email already exists");
        }
        customer.setCreatedAt(java.time.LocalDateTime.now());
        Customer saved = customerRepository.save(customer);
        saved.setPasswordHash(null); // don't expose password
        return ResponseEntity.ok(saved);
    }

    //  Login
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Optional<Customer> customerOpt = customerRepository.findByEmail(request.email);
        if (customerOpt.isPresent()) {
            Customer c = customerOpt.get();
            if (c.getPasswordHash().equals(request.password)) {
                c.setPasswordHash(null); // hide password
                return ResponseEntity.ok(c);
            }
        }
        return ResponseEntity.status(401).body("Invalid email or password");
    }

    // Optional: Get customer by ID
    @GetMapping("/{id}")
    public ResponseEntity<Customer> getCustomer(@PathVariable Long id) {
        return customerRepository.findById(id)
                .map(c -> {
                    c.setPasswordHash(null);
                    return ResponseEntity.ok(c);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<?> getAll(){
        List<Customer> all = customerRepository.findAll();
        return ResponseEntity.ok(all);
    }

    // DTO for login
    public static class LoginRequest {
        public String email;
        public String password;
    }
}
