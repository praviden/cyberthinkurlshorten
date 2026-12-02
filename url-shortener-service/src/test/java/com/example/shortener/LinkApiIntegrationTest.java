package com.example.shortener;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LinkApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsIdempotentlyRedirectsAndTracksClicks() throws Exception {
        String response = mockMvc.perform(post("/api/links")
                        .header("Idempotency-Key", "integration-key")
                        .contentType("application/json")
                        .content("{\"url\":\"https://example.com/article\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl", startsWith("http://localhost:8080/")))
                .andReturn().getResponse().getContentAsString();
        String shortCode = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).get("shortCode").asText();

        mockMvc.perform(post("/api/links")
                        .header("Idempotency-Key", "integration-key")
                        .contentType("application/json")
                        .content("{\"url\":\"https://example.com/article\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value(shortCode));

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/article"));

        mockMvc.perform(get("/api/links/" + shortCode + "/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clicks").value(1));
    }

    @Test
    void rejectsReusingIdempotencyKeyForDifferentRequest() throws Exception {
        mockMvc.perform(post("/api/links")
                        .header("Idempotency-Key", "conflict-key")
                        .contentType("application/json")
                        .content("{\"url\":\"https://example.com/first\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/links")
                        .header("Idempotency-Key", "conflict-key")
                        .contentType("application/json")
                        .content("{\"url\":\"https://example.com/second\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Idempotency-Key was already used for a different request"));
    }
}
