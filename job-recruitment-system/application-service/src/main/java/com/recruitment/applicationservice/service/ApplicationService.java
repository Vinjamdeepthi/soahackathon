package com.recruitment.applicationservice.service;

import com.recruitment.applicationservice.entity.Application;

import java.util.List;

public interface ApplicationService {
    // Method signatures mirror the API design table in the Review 1 report.
    // Implementations are added in Review 2.
    Application create(Application application);
    Application getById(Long id);
    List<Application> list();
    Application update(Long id, Application application);
}
