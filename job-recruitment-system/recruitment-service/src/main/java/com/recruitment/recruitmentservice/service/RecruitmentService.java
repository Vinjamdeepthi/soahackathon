package com.recruitment.recruitmentservice.service;

import com.recruitment.recruitmentservice.entity.Recruitment;

import java.util.List;

public interface RecruitmentService {
    // Method signatures mirror the API design table in the Review 1 report.
    // Implementations are added in Review 2.
    Recruitment create(Recruitment recruitment);
    Recruitment getById(Long id);
    List<Recruitment> list();
    Recruitment update(Long id, Recruitment recruitment);
}
