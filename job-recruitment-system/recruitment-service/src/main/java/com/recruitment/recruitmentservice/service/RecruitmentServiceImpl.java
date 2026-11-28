package com.recruitment.recruitmentservice.service;

import com.recruitment.recruitmentservice.entity.Recruitment;
import com.recruitment.recruitmentservice.repository.RecruitmentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RecruitmentServiceImpl implements RecruitmentService {

    private final RecruitmentRepository repository;
    private final ApplicationStatusSyncClient applicationStatusSyncClient;

    public RecruitmentServiceImpl(RecruitmentRepository repository,
                                  ApplicationStatusSyncClient applicationStatusSyncClient) {
        this.repository = repository;
        this.applicationStatusSyncClient = applicationStatusSyncClient;
    }

    @Override
    public Recruitment create(Recruitment recruitment) {
        return repository.save(recruitment);
    }

    @Override
    public Recruitment getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Recruitment not found: " + id));
    }

    @Override
    public List<Recruitment> list() {
        return repository.findAll();
    }

    @Override
    public Recruitment update(Long id, Recruitment changes) {
        Recruitment existing = getById(id);
        String previousFinalStatus = existing.getFinalStatus();

        if (changes.getApplicationId() != null) existing.setApplicationId(changes.getApplicationId());
        if (changes.getInterviewStatus() != null) existing.setInterviewStatus(changes.getInterviewStatus());
        if (changes.getFinalStatus() != null) existing.setFinalStatus(changes.getFinalStatus());

        Recruitment saved = repository.save(existing);

        boolean transitionedToRejected = !"REJECTED".equalsIgnoreCase(previousFinalStatus)
                && "REJECTED".equalsIgnoreCase(saved.getFinalStatus());
        if (transitionedToRejected) {
            applicationStatusSyncClient.markApplicationRejected(saved.getApplicationId());
        }

        return saved;
    }
}
