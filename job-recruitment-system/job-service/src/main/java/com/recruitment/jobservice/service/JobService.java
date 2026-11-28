
package com.recruitment.jobservice.service;

import com.recruitment.jobservice.entity.Job;

import java.util.List;

public interface JobService {

    // 1. CREATE JOB
    Job create(Job job);

    // 2. GET JOB BY ID
    Job getById(Long id);

    // 3. GET ALL JOBS
    List<Job> list();

    // 3b. FILTER JOBS BY ROLE, LOCATION, STATUS
    List<Job> list(String role, String location, String status);

    // 4. UPDATE JOB
    Job update(Long id, Job job);

    // 5. DELETE JOB
    void delete(Long id);
}
