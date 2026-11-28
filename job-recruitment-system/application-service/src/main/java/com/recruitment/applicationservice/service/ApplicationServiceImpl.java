package com.recruitment.applicationservice.service;

import com.recruitment.applicationservice.dto.JobSummaryDto;
import com.recruitment.applicationservice.dto.UserSummaryDto;
import com.recruitment.applicationservice.entity.Application;
import com.recruitment.applicationservice.repository.ApplicationRepository;
import com.recruitment.common.mail.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceImpl.class);

    private final ApplicationRepository repository;
    private final ExternalLookupService externalLookupService;
    private final EmailService emailService;

    public ApplicationServiceImpl(ApplicationRepository repository,
                                  ExternalLookupService externalLookupService,
                                  EmailService emailService) {
        this.repository = repository;
        this.externalLookupService = externalLookupService;
        this.emailService = emailService;
    }

    @Override
    public Application create(Application application) {
        if (application.getCandidateUsername() == null || application.getCandidateUsername().isBlank()) {
            resolveAuthenticatedCandidateUsername().ifPresent(application::setCandidateUsername);
        }
        Application saved = repository.save(application);
        notifyCandidate(saved, false);
        return saved;
    }

    @Override
    public Application getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Application not found: " + id));
    }

    @Override
    public List<Application> list() {
        return repository.findAll();
    }

    @Override
    public Application update(Long id, Application changes) {
        Application existing = getById(id);
        String previousStatus = existing.getStatus();

        if (changes.getJobId() != null) existing.setJobId(changes.getJobId());
        if (changes.getCandidateId() != null) existing.setCandidateId(changes.getCandidateId());
        if (changes.getResumeLink() != null) existing.setResumeLink(changes.getResumeLink());
        if (changes.getStatus() != null) existing.setStatus(changes.getStatus());

        Application saved = repository.save(existing);

        boolean transitionedToRejected = !"REJECTED".equalsIgnoreCase(previousStatus)
                && "REJECTED".equalsIgnoreCase(saved.getStatus());
        if (transitionedToRejected) {
            notifyCandidate(saved, true);
        }

        return saved;
    }

    private void notifyCandidate(Application application, boolean rejected) {
        Optional<UserSummaryDto> candidateOpt = externalLookupService.findCandidateUser(
                application.getCandidateId(),
                application.getCandidateUsername());
        if (candidateOpt.isEmpty() || candidateOpt.get().email() == null || candidateOpt.get().email().isBlank()) {
            log.warn("Skipping {} email for application {}: candidate email unavailable.",
                    rejected ? "rejection" : "confirmation", application.getApplicationId());
            return;
        }

        UserSummaryDto candidate = candidateOpt.get();
        String jobDisplay = formatJobDisplay(externalLookupService.findJob(application.getJobId()));
        String subject;
        StringBuilder body = new StringBuilder();
        body.append("Hello ").append(candidate.username()).append(",\n\n");

        if (rejected) {
            subject = jobDisplay != null
                    ? "Application Status Update: " + jobDisplay
                    : "Application Status Update";
            if (jobDisplay != null) {
                body.append("Your application for ").append(jobDisplay)
                        .append(" has been updated to REJECTED.\n\n");
            } else {
                body.append("Your job application (ID: ").append(application.getApplicationId())
                        .append(") has been updated to REJECTED.\n\n");
            }
            body.append("Thank you for your interest and time.\n\n");
        } else {
            subject = jobDisplay != null
                    ? "Application Received: " + jobDisplay
                    : "Job Application Confirmation";
            if (jobDisplay != null) {
                body.append("Your application for ").append(jobDisplay)
                        .append(" has been submitted successfully.\n");
            } else {
                body.append("Your job application (ID: ").append(application.getApplicationId())
                        .append(") has been submitted successfully.\n");
            }
            body.append("Current status: ").append(application.getStatus()).append("\n\n");
        }

        body.append("Best regards,\nOnline Job Recruitment Team");
        emailService.sendEmail(candidate.email(), subject, body.toString());
    }

    private String formatJobDisplay(Optional<JobSummaryDto> jobOpt) {
        if (jobOpt.isEmpty()) {
            return null;
        }
        JobSummaryDto job = jobOpt.get();
        if (job.role() == null || job.role().isBlank()) {
            return null;
        }
        if (job.companyName() != null && !job.companyName().isBlank()) {
            return job.role() + " at " + job.companyName();
        }
        return job.role();
    }

    private Optional<String> resolveAuthenticatedCandidateUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        boolean isCandidate = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CANDIDATE".equals(a.getAuthority()));
        if (!isCandidate) {
            return Optional.empty();
        }
        return Optional.ofNullable(authentication.getName());
    }
}
