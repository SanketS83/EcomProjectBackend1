package com.EcomProjectBackend.repository;

import com.EcomProjectBackend.entity.Enquiry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnquiryRepository extends JpaRepository<Enquiry,Long> {
}
