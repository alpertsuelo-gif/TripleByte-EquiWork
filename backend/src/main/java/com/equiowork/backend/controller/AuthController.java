package com.equiowork.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.equiowork.backend.dto.CompanySetupRequest;
import com.equiowork.backend.dto.CompanySetupResponse;
import com.equiowork.backend.dto.LoginRequest;
import com.equiowork.backend.dto.LoginResponse;
import com.equiowork.backend.dto.RegisterEmployeeRequest;
import com.equiowork.backend.dto.RegisterEmployerRequest;
import com.equiowork.backend.dto.RegisterResponse;
import com.equiowork.backend.exception.EmailAlreadyExistsException;
import com.equiowork.backend.exception.InvalidConsentException;
import com.equiowork.backend.exception.InvalidTokenException;
import com.equiowork.backend.model.Account;
import com.equiowork.backend.model.Company;
import com.equiowork.backend.model.Employee;
import com.equiowork.backend.model.Employer;
import com.equiowork.backend.repository.AccountRepository;
import com.equiowork.backend.repository.CompanyRepository;
import com.equiowork.backend.security.JwtUtil;

import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountRepository accountRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AccountRepository accountRepository, CompanyRepository companyRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        var accountOpt = accountRepository.findByEmail(request.getEmail());

        if (accountOpt.isPresent() && passwordEncoder.matches(request.getPassword(), accountOpt.get().getPasswordHash())) {
            Account account = accountOpt.get();
            // POLYMORPHISM: same call, different result depending on actual subclass
            String token = JwtUtil.generateToken(account.getId(), account.getEmail(), account.getRoleName());
            Company company = account instanceof Employer
                ? companyRepository.findByOwner_Id(account.getId()).orElse(null)
                : null;
            return ResponseEntity.ok(
                new LoginResponse("Login successful.", account.getId(), account.getEmail(), account.getRoleName(),
                    account.getFirstName(), account.getLastName(),
                    company == null ? null : company.getId(), company == null ? null : company.getName(), token)
            );
        }

        return ResponseEntity.status(401).body("Invalid email or password.");
    }

    @PostMapping("/register/employer")
    public ResponseEntity<?> registerEmployer(@Valid @RequestBody RegisterEmployerRequest request) {
        if (accountRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException("Email already registered.");
        }

        if (!request.isTermsAccepted()) {
            throw new InvalidConsentException("You must agree to the Collection Notice and Privacy Policy.");
        }

        Employer employer = new Employer();
        employer.setEmail(request.getEmail());
        employer.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        employer.setTermsAccepted(true);
        employer.setMarketingOptIn(request.isMarketingOptIn());
        employer.setConsentTimestamp(request.getConsentTimestamp());
        accountRepository.save(employer);

        String token = JwtUtil.generateToken(employer.getId(), employer.getEmail(), employer.getRoleName());

        return ResponseEntity.ok(
            new RegisterResponse(token, employer.getId(), employer.getEmail(), employer.getRoleName(),
                employer.getFirstName(), employer.getLastName(), null, null, "Registered successfully.")
        );
    }

    @PostMapping("/register/employer/company")
    public ResponseEntity<?> setupCompany(
        @Valid @RequestBody CompanySetupRequest request,
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new InvalidTokenException("Missing or invalid authorization token.");
        }

        Claims claims;
        try {
            claims = JwtUtil.parseToken(authHeader.substring(7));
        } catch (Exception e) {
            throw new InvalidTokenException("Invalid or expired token.");
        }

        Account account = accountRepository.findByEmail(claims.getSubject()).orElse(null);

        if (!(account instanceof Employer employer) || !employer.getEmail().equalsIgnoreCase(request.getEmail())) {
            throw new InvalidTokenException("Token does not match an employer account with this email.");
        }

        employer.setFirstName(request.getFirstName());
        employer.setLastName(request.getLastName());
        accountRepository.save(employer);

        Company company = new Company();
        company.setName(request.getCompanyName());
        company.setCountry(request.getCountry());
        company.setAreaCode(request.getAreaCode());
        company.setPhoneNumber(request.getPhoneNumber());
        company.setFullPhoneNumber(request.getFullPhoneNumber());
        company.setOwner(employer);
        companyRepository.save(company);

        String newToken = JwtUtil.generateToken(employer.getId(), employer.getEmail(), employer.getRoleName());

        return ResponseEntity.ok(new CompanySetupResponse(newToken, employer.getId(), company.getId(),
            employer.getEmail(), employer.getRoleName(), employer.getFirstName(), employer.getLastName(), company.getName()));
    }

    @PostMapping("/register/employee")
    public ResponseEntity<?> registerEmployee(@Valid @RequestBody RegisterEmployeeRequest request) {
        if (accountRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException("Email already registered.");
        }

        if (!request.isTermsAccepted()) {
            throw new InvalidConsentException("You must agree to the Collection Notice and Privacy Policy.");
        }

        Employee employee = new Employee();
        employee.setEmail(request.getEmail());
        employee.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        employee.setTermsAccepted(true);
        employee.setMarketingOptIn(request.isMarketingOptIn());
        employee.setConsentTimestamp(request.getConsentTimestamp());
        employee.setPreferredRoles(request.getPreferredRoles());
        employee.setPreferredLocations(request.getPreferredLocations());
        employee.setExpectedSalary(request.getExpectedSalary());
        employee.setSalaryPeriod(request.getSalaryPeriod());
        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setProfileLocation(request.getProfileLocation());
        employee.setProfileVisibility(request.getProfileVisibility());
        employee.setWorkRoles(request.getWorkRoles());
        employee.setResumeFileName(request.getResumeFileName());
        accountRepository.save(employee);

        String token = JwtUtil.generateToken(employee.getId(), employee.getEmail(), employee.getRoleName());

        return ResponseEntity.ok(
            new RegisterResponse(token, employee.getId(), employee.getEmail(), employee.getRoleName(),
                employee.getFirstName(), employee.getLastName(), null, null, "Registered successfully.")
        );
    }

}