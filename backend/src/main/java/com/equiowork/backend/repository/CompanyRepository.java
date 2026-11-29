package com.equiowork.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {
}