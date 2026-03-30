package com.EcomProjectBackend.controller;


import com.EcomProjectBackend.entity.Enquiry;
import com.EcomProjectBackend.service.EnquiryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enquiries")
@CrossOrigin(origins = "*")
public class EnquiryController {
    private final EnquiryService service;

    public EnquiryController(EnquiryService service) {
        this.service = service; }

    @PostMapping
    public ResponseEntity<Enquiry> create(@RequestBody Enquiry e) {
        return ResponseEntity.ok(service.create(e)); }

    @GetMapping
    public ResponseEntity<List<Enquiry>> all() {
        return ResponseEntity.ok(service.findAll()); }

    @GetMapping("/{id}")
    public ResponseEntity<Enquiry> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id)); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id); return ResponseEntity.ok().build(); }
}
