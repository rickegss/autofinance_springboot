package com.rickegss.autofinance.controller;

import com.rickegss.autofinance.entity.User;
import com.rickegss.autofinance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SubscriptionRestControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private static final String EMAIL = "rest-test@autofinance.com";

    @BeforeEach
    void setup() {
        userRepository.findByEmail(EMAIL).orElseGet(() ->
            userRepository.save(User.builder()
                .email(EMAIL)
                .password(passwordEncoder.encode("123456"))
                .name("Rest Test").build()));
    }

    @Test
    @WithMockUser(username = EMAIL)
    void criarEBuscar_ok() throws Exception {
        String body = """
            {"description":"Netflix","amount":39.90,"type":"DESPESA",
             "category":"Assinaturas","recurringType":"FIXED_DAY",
             "recurringDay":15,"startDate":"2025-01-01","active":true}
            """;

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.recurringType").value("FIXED_DAY"))
            .andExpect(jsonPath("$.recurringDay").value(15));

        mockMvc.perform(get("/api/subscriptions"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].description").value("Netflix"));
    }

    @Test
    @WithMockUser(username = EMAIL)
    void validacao_intervaloSemDia_retorna400() throws Exception {
        String body = """
            {"description":"X","amount":10,"type":"DESPESA",
             "category":"Outros","recurringType":"FIXED_DAY",
             "startDate":"2025-01-01"}
            """;

        mockMvc.perform(post("/api/subscriptions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest());
    }
}