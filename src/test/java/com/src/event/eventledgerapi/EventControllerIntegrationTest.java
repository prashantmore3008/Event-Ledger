package com.src.event.eventledgerapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.src.event.eventledgerapi.dto.EventRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class EventControllerIntegrationTest {

    @Autowired
    private WebApplicationContext wac;

    private MockMvc mvc;

    private ObjectMapper mapper;

    @BeforeEach
    void setup() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    }

    @Test
    void idempotency_duplicateSubmissionDoesNotChangeBalance() throws Exception {
        String account = "acct-idemp";
        EventRequest req = new EventRequest();
        req.setEventId("evt-idemp-1");
        req.setAccountId(account);
        req.setType("CREDIT");
        req.setAmount(new BigDecimal("100"));
        req.setCurrency("USD");
        req.setEventTimestamp(Instant.parse("2026-05-15T10:00:00Z"));

        String json = mapper.writeValueAsString(req);

        // first POST -> 201
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value("evt-idemp-1"));

        // balance should be 100
        String bal1 = mvc.perform(get("/accounts/" + account + "/balance"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(new BigDecimal(bal1)).isEqualByComparingTo(new BigDecimal("100"));

        // duplicate POST -> 200 (idempotent)
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("evt-idemp-1"));

        // balance should remain 100
        String bal2 = mvc.perform(get("/accounts/" + account + "/balance"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(new BigDecimal(bal2)).isEqualByComparingTo(new BigDecimal("100"));
    }

    @Test
    void outOfOrderArrival_listingIsChronologicalAndBalanceCorrect() throws Exception {
        String account = "acct-order";

        EventRequest later = new EventRequest();
        later.setEventId("evt-l"); later.setAccountId(account); later.setType("CREDIT"); later.setAmount(new BigDecimal("200")); later.setCurrency("USD"); later.setEventTimestamp(Instant.parse("2026-05-15T15:00:00Z"));
        EventRequest earlier = new EventRequest();
        earlier.setEventId("evt-e"); earlier.setAccountId(account); earlier.setType("DEBIT"); earlier.setAmount(new BigDecimal("50")); earlier.setCurrency("USD"); earlier.setEventTimestamp(Instant.parse("2026-05-15T14:00:00Z"));

        // post later first
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(later)))
                .andExpect(status().isCreated());
        // then earlier
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(earlier)))
                .andExpect(status().isCreated());

        // list should return earlier then later
        mvc.perform(get("/events?account=" + account))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-e"))
                .andExpect(jsonPath("$[1].eventId").value("evt-l"));

        // balance should be 150
        String bal = mvc.perform(get("/accounts/" + account + "/balance"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(new BigDecimal(bal)).isEqualByComparingTo(new BigDecimal("150"));
    }

    @Test
    void validationErrors_returnBadRequestWithFieldMessages() throws Exception {
        // missing required fields
        String body = "{}";
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.eventId").exists())
                .andExpect(jsonPath("$.accountId").exists())
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.amount").exists())
                .andExpect(jsonPath("$.currency").exists())
                .andExpect(jsonPath("$.eventTimestamp").exists());

        // amount <= 0
        EventRequest badAmt = new EventRequest();
        badAmt.setEventId("bad-amt"); badAmt.setAccountId("A"); badAmt.setType("CREDIT"); badAmt.setAmount(new BigDecimal("0")); badAmt.setCurrency("USD"); badAmt.setEventTimestamp(Instant.now());
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(badAmt)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.amount").value("amount must be greater than 0"));

        // invalid type
        EventRequest badType = new EventRequest();
        badType.setEventId("bad-type"); badType.setAccountId("A"); badType.setType("XFER"); badType.setAmount(new BigDecimal("10")); badType.setCurrency("USD"); badType.setEventTimestamp(Instant.now());
        mvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(badType)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("type must be CREDIT or DEBIT"));
    }
}
