
package com.recruitment.applicationservice.controller;

import com.recruitment.applicationservice.dto.*;
import com.recruitment.applicationservice.entity.Application;
import com.recruitment.applicationservice.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Application> submitApplication(
            @RequestBody ApplicationRequest request) {

        Application application = new Application();
        application.setJobId(request.jobId());
        application.setCandidateId(request.candidateId());
        application.setResumeLink(request.resumeLink());
        application.setStatus("SUBMITTED");

        return new ResponseEntity<>(
                service.create(application), HttpStatus.CREATED);
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<Application> getApplication(
            @PathVariable("applicationId") Long applicationId) {

        return ResponseEntity.ok(service.getById(applicationId));
    }

    @GetMapping
    public ResponseEntity<List<Application>> listApplications(
            @RequestParam(name = "candidateId", required = false) Long candidateId,
            @RequestParam(name = "jobId", required = false) Long jobId) {

        return ResponseEntity.ok(service.list());
    }

    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<Application> updateStatus(
            @PathVariable("applicationId") Long applicationId,
            @RequestBody ApplicationStatusRequest request) {

        Application application = new Application();
        application.setStatus(request.status());

        return ResponseEntity.ok(
                service.update(applicationId, application));
    }
}
