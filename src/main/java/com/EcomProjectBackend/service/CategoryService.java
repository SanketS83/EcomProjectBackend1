package com.EcomProjectBackend.service;

import com.EcomProjectBackend.entity.Category;
import com.EcomProjectBackend.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository repo;

    public CategoryService(CategoryRepository repo) {
        this.repo = repo;
    }

    public List<Category> findAll() {
        return repo.findAll();
    }

    public Category findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RuntimeException("Category not found"));
    }

    public Category create(Category c) {
        if (c.getName() != null && repo.existsByName(c.getName())) {
            throw new RuntimeException("Category already exists");
        }
        return repo.save(c);
    }

    public Category update(Long id, Category incoming) {
        Category existing = findById(id);

        existing.setName(incoming.getName());
        existing.setImageUrl(incoming.getImageUrl());
        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
}
