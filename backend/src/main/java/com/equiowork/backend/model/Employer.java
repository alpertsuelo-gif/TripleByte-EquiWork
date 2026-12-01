package com.equiowork.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Column;

@Entity
public class Employer extends Account {

    @Column(length = 120)
    private String roleTitle;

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

    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
}