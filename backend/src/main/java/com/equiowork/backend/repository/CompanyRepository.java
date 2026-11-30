package com.equiowork.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

import com.equiowork.backend.model.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByOwner_Id(Long ownerId);
}