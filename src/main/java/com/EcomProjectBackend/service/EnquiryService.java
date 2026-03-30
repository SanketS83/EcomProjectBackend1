package com.EcomProjectBackend.service;


import com.EcomProjectBackend.entity.Enquiry;
import com.EcomProjectBackend.repository.EnquiryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EnquiryService {
    private final EnquiryRepository repo;

    public EnquiryService(EnquiryRepository repo) {
        this.repo = repo;
    }

    public Enquiry create(Enquiry e) {
        return repo.save(e);
    }

    public List<Enquiry> findAll() { return repo.findAll(); }

    public Enquiry findById(Long id) { return repo.findById(id).orElseThrow(() -> new RuntimeException("Enquiry not found")); }

    public void delete(Long id) { repo.deleteById(id); }
}
