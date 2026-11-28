package com.recruitment.applicationservice.controller;

import com.recruitment.applicationservice.dto.*;
import com.recruitment.applicationservice.entity.Application;
import com.recruitment.applicationservice.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Endpoints below mirror the API design table for this service in the Review 1
// report. Each currently delegates to a stubbed service method (Review 2).
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }


    @PostMapping
    public ResponseEntity<Application> submitApplication(@RequestBody ApplicationRequest request) {
        Application application = new Application();
        application.setJobId(request.jobId());
        application.setCandidateId(request.candidateId());
        application.setResumeLink(request.resumeLink());
        application.setStatus("SUBMITTED");
        return new ResponseEntity<>(service.create(application), HttpStatus.CREATED);
    }


    @GetMapping("/{applicationId}")
    public ResponseEntity<Application> getApplication(@PathVariable Long applicationId) {
        return ResponseEntity.ok(service.getById(applicationId));
    }


    @GetMapping
    public ResponseEntity<List<Application>> listApplications(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Long jobId) {
        // TODO Review 2: filter by candidateId (candidate view) or jobId (recruiter view)
        return ResponseEntity.ok(service.list());
    }


    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<Application> updateStatus(@PathVariable Long applicationId,
                                                      @RequestBody ApplicationStatusRequest request) {
        Application application = new Application();
        application.setStatus(request.status());
        return ResponseEntity.ok(service.update(applicationId, application));
    }

}
