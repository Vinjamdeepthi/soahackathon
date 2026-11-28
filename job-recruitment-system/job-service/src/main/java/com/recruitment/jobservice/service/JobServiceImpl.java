package com.recruitment.jobservice.service;

import com.recruitment.jobservice.entity.Job;
import com.recruitment.jobservice.repository.JobRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class JobServiceImpl implements JobService {

    private final JobRepository repository;

    public JobServiceImpl(JobRepository repository) {
        this.repository = repository;
    }

    @Override
    public Job create(Job job) {
        return repository.save(job);
    }

    @Override
    public Job getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Job not found: " + id));
    }

    @Override
    public List<Job> list() {
        return list(null, null, null);
    }

    @Override
    public List<Job> list(String role, String location, String status) {
        return repository.findAll().stream()
                .filter(j -> role == null || role.isBlank() || (j.getRole() != null && j.getRole().toLowerCase().contains(role.trim().toLowerCase())))
                .filter(j -> location == null || location.isBlank() || (j.getLocation() != null && j.getLocation().toLowerCase().contains(location.trim().toLowerCase())))
                .filter(j -> status == null || status.isBlank() || (j.getStatus() != null && j.getStatus().equalsIgnoreCase(status.trim())))
                .toList();
    }
    @Override
    public void delete(Long id) {
        Job job = getById(id);
        repository.delete(job);
    }

    @Override
    public Job update(Long id, Job changes) {
        Job existing = getById(id);
        if (changes.getCompanyName() != null) existing.setCompanyName(changes.getCompanyName());
        if (changes.getRole() != null) existing.setRole(changes.getRole());
        if (changes.getLocation() != null) existing.setLocation(changes.getLocation());
        if (changes.getStatus() != null) existing.setStatus(changes.getStatus());
        return repository.save(existing);
    }
}
