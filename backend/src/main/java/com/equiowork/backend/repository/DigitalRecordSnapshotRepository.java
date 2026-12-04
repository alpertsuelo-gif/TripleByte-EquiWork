package com.equiowork.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.equiowork.backend.model.DigitalRecordSnapshot;

public interface DigitalRecordSnapshotRepository extends JpaRepository<DigitalRecordSnapshot, Long> {
    List<DigitalRecordSnapshot> findByEmployer_IdOrderByPostedAtDescIdDesc(Long employerId);
    Optional<DigitalRecordSnapshot> findBySourceJobId(Long sourceJobId);
}
