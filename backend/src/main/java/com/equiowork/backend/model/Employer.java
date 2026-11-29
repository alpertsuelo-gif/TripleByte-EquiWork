package com.equiowork.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;

@Entity
public class Employer extends Account {

    @OneToOne(mappedBy = "owner")
    private Company company;

    @Override
    public String getDashboardPath() {
        return "employerLanding/employer.html"; // POLYMORPHISM: different answer than Employee
    }

    @Override
    public String getRoleName() {
        return "EMPLOYER";
    }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
}