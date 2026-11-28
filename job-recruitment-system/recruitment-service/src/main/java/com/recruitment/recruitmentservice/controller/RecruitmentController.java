
package com.recruitment.recruitmentservice.controller;

import com.recruitment.recruitmentservice.dto.*;
import com.recruitment.recruitmentservice.entity.Recruitment;
import com.recruitment.recruitmentservice.service.RecruitmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruitment")
public class RecruitmentController {

    private final RecruitmentService service;

    public RecruitmentController(RecruitmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Recruitment> createRecruitmentRecord(
            @RequestBody RecruitmentRequest request) {

        Recruitment recruitment = new Recruitment();
        recruitment.setApplicationId(request.applicationId());
        recruitment.setInterviewStatus("SCHEDULED");
        recruitment.setFinalStatus("PENDING");

        return new ResponseEntity<>(
                service.create(recruitment), HttpStatus.CREATED);
    }

    @GetMapping("/{recruitmentId}")
    public ResponseEntity<Recruitment> getRecruitmentRecord(
            @PathVariable("recruitmentId") Long recruitmentId) {

        return ResponseEntity.ok(service.getById(recruitmentId));
    }

    @PatchMapping("/{recruitmentId}/interview-status")
    public ResponseEntity<Recruitment> updateInterviewStatus(
            @PathVariable("recruitmentId") Long recruitmentId,
            @RequestBody InterviewStatusRequest request) {

        Recruitment recruitment = new Recruitment();
        recruitment.setInterviewStatus(request.interviewStatus());

        return ResponseEntity.ok(
                service.update(recruitmentId, recruitment));
    }

    @PatchMapping("/{recruitmentId}/final-status")
    public ResponseEntity<Recruitment> updateFinalStatus(
            @PathVariable("recruitmentId") Long recruitmentId,
            @RequestBody FinalStatusRequest request) {

        Recruitment recruitment = new Recruitment();
        recruitment.setFinalStatus(request.finalStatus());

        return ResponseEntity.ok(
                service.update(recruitmentId, recruitment));
    }
}
