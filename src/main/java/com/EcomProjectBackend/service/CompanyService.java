package com.EcomProjectBackend.service;


import com.EcomProjectBackend.entity.Company;
import com.EcomProjectBackend.repository.CompanyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CompanyService {
    private final CompanyRepository repo;

    public CompanyService(CompanyRepository repo) {
        this.repo = repo;
    }

    public List<Company> findAll() { return repo.findAll(); }

    public Company findById(Long id) { return repo.findById(id).orElseThrow(() -> new RuntimeException("Company not found")); }

    public Company create(Company c) {
        if (c.getName() != null && repo.existsByName(c.getName())) {
            throw new RuntimeException("Company already exists");
        }
        return repo.save(c);
    }

    public Company update(Long id, Company incoming) {
        Company existing = findById(id);
        existing.setName(incoming.getName());
        existing.setLogoUrl(incoming.getLogoUrl());
        return repo.save(existing);
    }

    public void delete(Long id) { repo.deleteById(id); }
}
