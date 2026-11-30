package com.equiowork.backend.service;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.equiowork.backend.model.JobPosting;
import com.equiowork.backend.repository.JobPostingRepository;

@Component
public class JobCatalogInitializer implements CommandLineRunner {

    private final JobPostingRepository jobRepository;

    public JobCatalogInitializer(JobPostingRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Override
    public void run(String... args) {
        if (jobRepository.count() > 0) {
            return;
        }
        jobRepository.saveAll(List.of(
            sample("Laundry", "Household & Care", "Batangas City", "Part-time", 500, "day",
                "Tomorrow, 8:00 AM",
                "Weekly washing, drying, and folding of clothes and linens. Laundry equipment is provided on-site."),
            sample("Carpenter", "Construction & Trades", "Malvar, Batangas", "Full-time", 18000, "month",
                "Dec 1, 2026 • 7:30 AM",
                "Residential cabinet making, door installation, and light wood framing projects around Malvar."),
            sample("Gardening", "Construction & Trades", "Batangas City", "Part-time", 500, "day",
                "Tomorrow, 7:00 AM",
                "Yard cleanup, grass trimming, pruning ornamental plants, and basic garden upkeep."),
            sample("Delivery & Family Driver", "Driving & Delivery", "Santa Rosa, Laguna", "Full-time", 750, "day",
                "Nov 30, 2026 • 6:30 AM",
                "Local grocery deliveries and school or errand runs within Santa Rosa and nearby towns.")
        ));
    }

    private JobPosting sample(
        String title,
        String category,
        String location,
        String employmentType,
        double rateAmount,
        String rateUnit,
        String startSchedule,
        String description
    ) {
        JobPosting job = new JobPosting();
        job.setTitle(title);
        job.setCategory(category);
        job.setLocation(location);
        job.setEmploymentType(employmentType);
        job.setRateAmount(rateAmount);
        job.setRateUnit(rateUnit);
        job.setStartSchedule(startSchedule);
        job.setDescription(description);
        return job;
    }
}
