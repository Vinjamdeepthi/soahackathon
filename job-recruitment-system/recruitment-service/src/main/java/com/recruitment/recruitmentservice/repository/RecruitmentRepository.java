package com.recruitment.recruitmentservice.repository;

import com.recruitment.recruitmentservice.entity.Recruitment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecruitmentRepository extends JpaRepository<Recruitment, Long> {
    // Review 2: add derived query methods here (e.g. findByStatus, findByJobId)
    // once the corresponding service-layer logic is implemented.
}
