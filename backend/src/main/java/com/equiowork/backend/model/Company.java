package com.equiowork.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "companies")
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String country;
    private String areaCode;
    private String phoneNumber;
    private String fullPhoneNumber;

    @Column(length = 120)
    private String industry;

    @Column(length = 180)
    private String location;

    @Column(length = 40)
    private String teamSize;

    @Column(length = 255)
    private String website;

    @Column(length = 1200)
    private String bio;

    @Column(length = 80)
    private String timezone;

    @Column(nullable = false)
    private boolean publicVisibility = true;

    @OneToOne
    @JoinColumn(name = "owner_id", unique = true)
    private Employer owner;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getAreaCode() { return areaCode; }
    public void setAreaCode(String areaCode) { this.areaCode = areaCode; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getFullPhoneNumber() { return fullPhoneNumber; }
    public void setFullPhoneNumber(String fullPhoneNumber) { this.fullPhoneNumber = fullPhoneNumber; }

    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getTeamSize() { return teamSize; }
    public void setTeamSize(String teamSize) { this.teamSize = teamSize; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public boolean isPublicVisibility() { return publicVisibility; }
    public void setPublicVisibility(boolean publicVisibility) { this.publicVisibility = publicVisibility; }

    public Employer getOwner() { return owner; }
    public void setOwner(Employer owner) { this.owner = owner; }
}