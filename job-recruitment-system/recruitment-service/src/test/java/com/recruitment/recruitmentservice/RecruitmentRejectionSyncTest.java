package com.recruitment.recruitmentservice;

import com.recruitment.common.security.JwtUtil;
import com.recruitment.recruitmentservice.entity.Recruitment;
import com.recruitment.recruitmentservice.repository.RecruitmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:recruitment_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class RecruitmentRejectionSyncTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecruitmentRepository repository;

    @Autowired
    private JwtUtil jwtUtil;

    @MockBean
    private RestTemplate restTemplate;

    private String recruiterToken;
    private String candidateToken;

    @BeforeEach
    void setup() {
        repository.deleteAll();
        recruiterToken = jwtUtil.generateToken("recruiter1", "RECRUITER");
        candidateToken = jwtUtil.generateToken("candidate1", "CANDIDATE");
    }

    @Test
    void finalStatusRejectedSyncsApplicationServiceOnce() throws Exception {
        Recruitment rec = new Recruitment();
        rec.setApplicationId(55L);
        rec.setInterviewStatus("COMPLETED");
        rec.setFinalStatus("PENDING");
        rec = repository.save(rec);

        when(restTemplate.exchange(
                eq("http://application-service/api/applications/{applicationId}/status"),
                eq(HttpMethod.PATCH),
                any(HttpEntity.class),
                eq(Void.class),
                eq(55L)))
                .thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(patch("/api/recruitment/{id}/final-status", rec.getRecruitmentId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"finalStatus\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalStatus").value("REJECTED"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<HttpEntity<Map<String, String>>> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate, times(1)).exchange(
                eq("http://application-service/api/applications/{applicationId}/status"),
                eq(HttpMethod.PATCH),
                entityCaptor.capture(),
                eq(Void.class),
                eq(55L));

        assertThat(entityCaptor.getValue().getBody()).containsEntry("status", "REJECTED");
        assertThat(entityCaptor.getValue().getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer " + recruiterToken);

        // Second REJECTED update should not re-trigger sync
        mockMvc.perform(patch("/api/recruitment/{id}/final-status", rec.getRecruitmentId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"finalStatus\":\"REJECTED\"}"))
                .andExpect(status().isOk());

        verify(restTemplate, times(1)).exchange(
                eq("http://application-service/api/applications/{applicationId}/status"),
                eq(HttpMethod.PATCH),
                any(HttpEntity.class),
                eq(Void.class),
                eq(55L));
    }

    @Test
    void nonRejectedFinalStatusDoesNotSyncRejectionAndCandidateIsForbidden() throws Exception {
        Recruitment rec = new Recruitment();
        rec.setApplicationId(66L);
        rec.setInterviewStatus("COMPLETED");
        rec.setFinalStatus("PENDING");
        rec = repository.save(rec);

        mockMvc.perform(patch("/api/recruitment/{id}/final-status", rec.getRecruitmentId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"finalStatus\":\"SELECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalStatus").value("SELECTED"));

        verify(restTemplate, never()).exchange(any(), any(), any(), eq(Void.class), any(Long.class));

        mockMvc.perform(post("/api/recruitment")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":66}"))
                .andExpect(status().isForbidden());
    }
}
