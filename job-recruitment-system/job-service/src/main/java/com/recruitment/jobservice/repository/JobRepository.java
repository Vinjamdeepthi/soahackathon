package com.recruitment.jobservice.repository;

import com.recruitment.jobservice.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {
    // Review 2: add derived query methods here (e.g. findByStatus, findByJobId)
    // once the corresponding service-layer logic is implemented.
}
