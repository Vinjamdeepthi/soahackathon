package com.recruitment.jobservice;

import com.recruitment.common.security.JwtUtil;
import com.recruitment.jobservice.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:job_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class JobServiceCrudTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JwtUtil jwtUtil;

    private String recruiterToken;
    private String candidateToken;

    @BeforeEach
    void setup() {
        jobRepository.deleteAll();
        recruiterToken = jwtUtil.generateToken("recruiter1", "RECRUITER");
        candidateToken = jwtUtil.generateToken("candidate1", "CANDIDATE");
    }

    @Test
    void recruiterCrudAndCandidateAuthorizationWork() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Acme\",\"role\":\"Backend Engineer\",\"location\":\"Bengaluru\",\"status\":\"OPEN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Acme\",\"role\":\"Backend Engineer\",\"location\":\"Bengaluru\",\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("Backend Engineer"));

        Long jobId = jobRepository.findAll().get(0).getJobId();

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Acme"));

        mockMvc.perform(put("/api/jobs/{jobId}", jobId)
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Acme\",\"role\":\"Senior Engineer\",\"location\":\"Remote\",\"status\":\"OPEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("Senior Engineer"));

        mockMvc.perform(patch("/api/jobs/{jobId}/status", jobId)
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(delete("/api/jobs/{jobId}", jobId)
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void filterJobsByRoleLocationAndStatus() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Google\",\"role\":\"Java Engineer\",\"location\":\"Bengaluru\",\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Microsoft\",\"role\":\"Frontend React\",\"location\":\"Hyderabad\",\"status\":\"CLOSED\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/jobs").param("role", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Google"));

        mockMvc.perform(get("/api/jobs").param("location", "Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Microsoft"));

        mockMvc.perform(get("/api/jobs").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Google"));

        mockMvc.perform(get("/api/jobs").param("location", "Tokyo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
