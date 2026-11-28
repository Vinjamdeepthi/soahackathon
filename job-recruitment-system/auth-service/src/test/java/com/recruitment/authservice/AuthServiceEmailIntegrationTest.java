package com.recruitment.authservice;

import com.recruitment.authservice.repository.AppUserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "spring.mail.username=noreply@recruitment.test",
        "jwt.secret=kl-university-24sdcs03a-soa-review1-job-recruitment-secret-key-2026"
})
@AutoConfigureMockMvc
class AuthServiceEmailIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @MockBean
    private JavaMailSender mailSender;

    @BeforeEach
    void cleanDb() {
        userRepository.deleteAll();
    }

    @Test
    void registerWithEmailSucceedsAndSendsWelcomeEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "candidate1",
                                  "password": "pass123",
                                  "role": "CANDIDATE",
                                  "email": "candidate1@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("registered"))
                .andExpect(jsonPath("$.username").value("candidate1"))
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.email").value("candidate1@example.com"))
                .andExpect(jsonPath("$.id").isNumber());

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).containsExactly("candidate1@example.com");
        assertThat(sent.getFrom()).isEqualTo("noreply@recruitment.test");
        assertThat(sent.getText()).contains("successful");
    }

    @Test
    void duplicateUsernameDoesNotSendEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "dupuser",
                                  "password": "pass123",
                                  "role": "CANDIDATE",
                                  "email": "dup@example.com"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "dupuser",
                                  "password": "pass123",
                                  "role": "CANDIDATE",
                                  "email": "dup2@example.com"
                                }
                                """))
                .andExpect(status().isConflict());

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void invalidRoleDoesNotSendEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "badrole",
                                  "password": "pass123",
                                  "role": "ADMIN",
                                  "email": "bad@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void legacyRegisterWithoutEmailRemainsBackwardCompatibleAndLoginWorks() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "recruiter1",
                                  "password": "pass123",
                                  "role": "RECRUITER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("recruiter1"))
                .andExpect(jsonPath("$.role").value("RECRUITER"));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "recruiter1",
                                  "password": "pass123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("recruiter1"))
                .andExpect(jsonPath("$.role").value("RECRUITER"))
                .andExpect(jsonPath("$.userId").isNumber());

        var user = userRepository.findByUsername("recruiter1").orElseThrow();
        mockMvc.perform(get("/api/internal/users/{id}", user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("recruiter1"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void mailFailureDoesNotBreakRegistration() throws Exception {
        doThrow(new MailSendException("SMTP unavailable"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "resilientuser",
                                  "password": "pass123",
                                  "role": "CANDIDATE",
                                  "email": "resilient@example.com"
                                }
                                """))
                .andExpect(status().isCreated());

        assertThat(userRepository.findByUsername("resilientuser")).isPresent();
    }
}
