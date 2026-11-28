package com.recruitment.jobservice.controller;

import com.recruitment.jobservice.dto.*;
import com.recruitment.jobservice.entity.Job;
import com.recruitment.jobservice.service.JobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Endpoints below mirror the API design table for this service in the Review 1
// report. Each currently delegates to a stubbed service method (Review 2).
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService service;

    public JobController(JobService service) {
        this.service = service;
    }


    @PostMapping
    public ResponseEntity<Job> createJob(@RequestBody JobRequest request) {
        Job job = new Job();
        job.setCompanyName(request.companyName());
        job.setRole(request.role());
        job.setLocation(request.location());
        job.setStatus(request.status());
        return new ResponseEntity<>(service.create(job), HttpStatus.CREATED);
    }


    @GetMapping
    public ResponseEntity<List<Job>> listJobs(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(service.list(role, location, status));
    }


    @GetMapping("/{jobId}")
    public ResponseEntity<Job> getJob(@PathVariable Long jobId) {
        return ResponseEntity.ok(service.getById(jobId));
    }


    @PutMapping("/{jobId}")
    public ResponseEntity<Job> updateJob(@PathVariable Long jobId, @RequestBody JobRequest request) {
        Job job = new Job();
        job.setCompanyName(request.companyName());
        job.setRole(request.role());
        job.setLocation(request.location());
        job.setStatus(request.status());
        return ResponseEntity.ok(service.update(jobId, job));
    }
    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(
            @PathVariable("jobId") Long jobId) {

        service.delete(jobId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<Job> updateJobStatus(@PathVariable Long jobId, @RequestBody JobStatusRequest request) {
        Job job = new Job();
        job.setStatus(request.status());
        return ResponseEntity.ok(service.update(jobId, job));
    }

}
