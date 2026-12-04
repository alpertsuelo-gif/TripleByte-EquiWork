package com.equiowork.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByOwner_Id(Long employerId);
}