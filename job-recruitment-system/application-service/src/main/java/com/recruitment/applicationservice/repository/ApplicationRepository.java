package com.recruitment.applicationservice.repository;

import com.recruitment.applicationservice.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    // Review 2: add derived query methods here (e.g. findByStatus, findByJobId)
    // once the corresponding service-layer logic is implemented.
}
