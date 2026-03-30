package com.EcomProjectBackend.service;


import com.EcomProjectBackend.entity.Feedback;
import com.EcomProjectBackend.repository.FeedbackRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FeedbackService {
    private final FeedbackRepository repo;

    public FeedbackService(FeedbackRepository repo) {
        this.repo = repo;
    }

    public Feedback create(Feedback f) { return repo.save(f); }

    public List<Feedback> findAll() { return repo.findAll(); }

    public Feedback findById(Long id) { return repo.findById(id).orElseThrow(() -> new RuntimeException("Feedback not found")); }

    public void delete(Long id) { repo.deleteById(id); }
}
