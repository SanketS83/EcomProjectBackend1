package com.EcomProjectBackend.controller;

import com.EcomProjectBackend.entity.Admin;
import com.EcomProjectBackend.repository.AdminRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {
    private final AdminRepository repo;
    public AdminController(AdminRepository repo){ this.repo = repo; }

    @PostMapping("/create")
    public ResponseEntity<Admin> create(@RequestBody Admin a){

        return ResponseEntity.ok(repo.save(a));
    }

    // very simple auth for dev (replace with real auth later)
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Admin request){
        Admin admin = repo.findAll().stream().filter(a -> a.getUsername().equals(request.getUsername())).findFirst().orElse(null);
        if (admin != null && admin.getPasswordHash().equals(request.getPasswordHash())) {
            return ResponseEntity.ok(admin);
        }
        return ResponseEntity.status(401).body("Invalid credentials");
    }
}
