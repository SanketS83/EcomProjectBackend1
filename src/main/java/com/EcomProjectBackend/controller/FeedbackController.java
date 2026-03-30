package com.EcomProjectBackend.controller;


import com.EcomProjectBackend.entity.Feedback;
import com.EcomProjectBackend.service.FeedbackService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@CrossOrigin(origins = "*")
public class FeedbackController {
    private final FeedbackService service;

    public FeedbackController(FeedbackService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Feedback> create(@RequestBody Feedback f) { return ResponseEntity.ok(service.create(f)); }

    @GetMapping
    public ResponseEntity<List<Feedback>> all() { return ResponseEntity.ok(service.findAll()); }

    @GetMapping("/{id}")
    public ResponseEntity<Feedback> get(@PathVariable Long id) { return ResponseEntity.ok(service.findById(id)); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.ok().build(); }
}
