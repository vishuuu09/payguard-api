package com.saivishal.payguard.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentControllerTest {

    private static final String API_KEY = "test-key";
    private static final String BODY = "{\"customerId\":\"C1\",\"amount\":250.00,\"currency\":\"inr\"}";

    @Autowired
    MockMvc mvc;

    private MvcResult createPayment(String key) throws Exception {
        return mvc.perform(post("/api/payments")
                        .header("X-API-Key", API_KEY)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andReturn();
    }

    @Test
    void rejectsRequestsWithoutApiKey() throws Exception {
        mvc.perform(get("/api/payments").param("customerId", "C1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsPaymentThenReplaysSameIdempotencyKey() throws Exception {
        String key = UUID.randomUUID().toString();

        MvcResult first = createPayment(key);
        MvcResult second = createPayment(key);

        assertEquals(201, first.getResponse().getStatus());
        assertEquals(200, second.getResponse().getStatus());
        String firstId = JsonPath.read(first.getResponse().getContentAsString(), "$.id");
        String secondId = JsonPath.read(second.getResponse().getContentAsString(), "$.id");
        assertEquals(firstId, secondId);
    }

    @Test
    void rejectsInvalidAmount() throws Exception {
        mvc.perform(post("/api/payments")
                        .header("X-API-Key", API_KEY)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"C1\",\"amount\":0,\"currency\":\"INR\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void refundWorksOnceThenConflicts() throws Exception {
        MvcResult created = createPayment(UUID.randomUUID().toString());
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mvc.perform(post("/api/payments/" + id + "/refund").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        mvc.perform(post("/api/payments/" + id + "/refund").header("X-API-Key", API_KEY))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsSummaryForExistingPayment() throws Exception {
        MvcResult created = createPayment(UUID.randomUUID().toString());
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/payments/" + id + "/summary").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").exists());
    }

    @Test
    void unknownPaymentReturns404() throws Exception {
        mvc.perform(get("/api/payments/" + UUID.randomUUID()).header("X-API-Key", API_KEY))
                .andExpect(status().isNotFound());
    }
}
