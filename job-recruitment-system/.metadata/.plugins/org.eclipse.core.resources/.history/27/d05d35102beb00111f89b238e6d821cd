package com.recruitment.recruitmentservice.controller;

import com.recruitment.recruitmentservice.dto.*;
import com.recruitment.recruitmentservice.entity.Recruitment;
import com.recruitment.recruitmentservice.service.RecruitmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Endpoints below mirror the API design table for this service in the Review 1
// report. Each currently delegates to a stubbed service method (Review 2).
@RestController
@RequestMapping("/api/recruitment")
public class RecruitmentController {

    private final RecruitmentService service;

    public RecruitmentController(RecruitmentService service) {
        this.service = service;
    }


    @PostMapping
    public ResponseEntity<Recruitment> createRecruitmentRecord(@RequestBody RecruitmentRequest request) {
        Recruitment recruitment = new Recruitment();
        recruitment.setApplicationId(request.applicationId());
        recruitment.setInterviewStatus("SCHEDULED");
        recruitment.setFinalStatus("PENDING");
        return new ResponseEntity<>(service.create(recruitment), HttpStatus.CREATED);
    }


    @GetMapping("/{recruitmentId}")
    public ResponseEntity<Recruitment> getRecruitmentRecord(@PathVariable Long recruitmentId) {
        return ResponseEntity.ok(service.getById(recruitmentId));
    }


    @PatchMapping("/{recruitmentId}/interview-status")
    public ResponseEntity<Recruitment> updateInterviewStatus(@PathVariable Long recruitmentId,
                                                               @RequestBody InterviewStatusRequest request) {
        Recruitment recruitment = new Recruitment();
        recruitment.setInterviewStatus(request.interviewStatus());
        return ResponseEntity.ok(service.update(recruitmentId, recruitment));
    }


    @PatchMapping("/{recruitmentId}/final-status")
    public ResponseEntity<Recruitment> updateFinalStatus(@PathVariable Long recruitmentId,
                                                           @RequestBody FinalStatusRequest request) {
        Recruitment recruitment = new Recruitment();
        recruitment.setFinalStatus(request.finalStatus());
        return ResponseEntity.ok(service.update(recruitmentId, recruitment));
    }

}
