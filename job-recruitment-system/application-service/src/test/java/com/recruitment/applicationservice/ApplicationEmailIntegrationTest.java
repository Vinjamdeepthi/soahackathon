package com.recruitment.applicationservice;

import com.recruitment.applicationservice.dto.JobSummaryDto;
import com.recruitment.applicationservice.dto.UserSummaryDto;
import com.recruitment.applicationservice.entity.Application;
import com.recruitment.applicationservice.repository.ApplicationRepository;
import com.recruitment.common.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:application_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "spring.mail.username=noreply@recruitment.test"
})
@AutoConfigureMockMvc
class ApplicationEmailIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @MockBean
    private JavaMailSender mailSender;

    @MockBean
    private RestTemplate restTemplate;

    private String candidateToken;
    private String recruiterToken;

    @BeforeEach
    void setup() {
        applicationRepository.deleteAll();
        candidateToken = jwtUtil.generateToken("candidate1", "CANDIDATE");
        recruiterToken = jwtUtil.generateToken("recruiter1", "RECRUITER");
    }

    @Test
    void applyForJobSendsConfirmationEmailWithJobTitle() throws Exception {
        when(restTemplate.getForObject("http://auth-service/api/internal/users/{id}", UserSummaryDto.class, 2L))
                .thenReturn(new UserSummaryDto(2L, "candidate1", "CANDIDATE", "candidate1@example.com"));
        when(restTemplate.getForObject("http://job-service/api/jobs/{jobId}", JobSummaryDto.class, 10L))
                .thenReturn(new JobSummaryDto(10L, "Acme Corp", "Backend Engineer", "Bengaluru", "OPEN"));

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jobId": 10,
                                  "candidateId": 2,
                                  "resumeLink": "https://example.com/resume.pdf"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).containsExactly("candidate1@example.com");
        assertThat(sent.getSubject()).contains("Backend Engineer");
        assertThat(sent.getText()).contains("Backend Engineer at Acme Corp");
    }

    @Test
    void applyNeverUsesRecruiterEmailAndFallsBackToCandidateJwtUsername() throws Exception {
        when(restTemplate.getForObject("http://auth-service/api/internal/users/{id}", UserSummaryDto.class, 1L))
                .thenReturn(new UserSummaryDto(1L, "recruiter1", "RECRUITER", "recruiter1@example.com"));
        when(restTemplate.getForObject("http://auth-service/api/internal/users/by-username/{username}",
                UserSummaryDto.class, "candidate1"))
                .thenReturn(new UserSummaryDto(2L, "candidate1", "CANDIDATE", "candidate1@example.com"));
        when(restTemplate.getForObject("http://job-service/api/jobs/{jobId}", JobSummaryDto.class, 10L))
                .thenThrow(new RestClientException("job-service temporarily unavailable"));

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jobId": 10,
                                  "candidateId": 1,
                                  "resumeLink": "https://example.com/resume.pdf"
                                }
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("candidate1@example.com");
    }

    @Test
    void rejectionSendsSingleEmailOnlyWhenStatusChangesToRejected() throws Exception {
        Application app = new Application();
        app.setJobId(10L);
        app.setCandidateId(2L);
        app.setResumeLink("https://example.com/resume.pdf");
        app.setStatus("SUBMITTED");
        app = applicationRepository.save(app);

        when(restTemplate.getForObject("http://auth-service/api/internal/users/{id}", UserSummaryDto.class, 2L))
                .thenReturn(new UserSummaryDto(2L, "candidate1", "CANDIDATE", "candidate1@example.com"));
        when(restTemplate.getForObject("http://job-service/api/jobs/{jobId}", JobSummaryDto.class, 10L))
                .thenReturn(new JobSummaryDto(10L, "Acme Corp", "Backend Engineer", "Bengaluru", "OPEN"));

        // Non-rejection status update should not send rejection email
        mockMvc.perform(patch("/api/applications/{id}/status", app.getApplicationId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        // Transition to REJECTED sends exactly 1 email
        mockMvc.perform(patch("/api/applications/{id}/status", app.getApplicationId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("candidate1@example.com");
        assertThat(captor.getValue().getText()).contains("REJECTED").contains("Backend Engineer");

        // Second REJECTED update must NOT send duplicate email
        mockMvc.perform(patch("/api/applications/{id}/status", app.getApplicationId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk());
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void roleAuthorizationAndResilientMailFailureWorkCorrectly() throws Exception {
        Application app = new Application();
        app.setJobId(10L);
        app.setCandidateId(2L);
        app.setResumeLink("https://example.com/resume.pdf");
        app.setStatus("SUBMITTED");
        app = applicationRepository.save(app);

        // Candidate cannot update status
        mockMvc.perform(patch("/api/applications/{id}/status", app.getApplicationId())
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isForbidden());

        // Recruiter cannot submit an application
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":10,\"candidateId\":2,\"resumeLink\":\"https://example.com/r.pdf\"}"))
                .andExpect(status().isForbidden());

        // Mail failure does not roll back status update
        when(restTemplate.getForObject("http://auth-service/api/internal/users/{id}", UserSummaryDto.class, 2L))
                .thenReturn(new UserSummaryDto(2L, "candidate1", "CANDIDATE", "candidate1@example.com"));
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(patch("/api/applications/{id}/status", app.getApplicationId())
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }
}
