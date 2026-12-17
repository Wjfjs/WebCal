package com.webcal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CalculatorFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void clearHistory() throws Exception {
        mvc.perform(delete("/api/history")).andExpect(status().isNoContent());
    }

    private void calculate(String expression) throws Exception {
        mvc.perform(post("/api/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"expression\":\"" + expression + "\"}"));
    }

    // 테스트 17
    @Test
    void calculatedExpressionAppearsFirstInHistory() throws Exception {
        calculate("1+1");
        calculate("(1+2)*3");

        mvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].expression").value("(1+2)*3"))
                .andExpect(jsonPath("$[0].result").value("9"))
                .andExpect(jsonPath("$[1].expression").value("1+1"));
    }

    // UI 정적 리소스 제공 확인
    @Test
    void servesCalculatorPageAtRoot() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"result\"")))
                .andExpect(content().string(containsString("id=\"history\"")));
        mvc.perform(get("/app.js")).andExpect(status().isOk());
        mvc.perform(get("/style.css")).andExpect(status().isOk());
    }

    @Test
    void failedCalculationIsNotRecorded() throws Exception {
        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expression\":\"1/0\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DIVISION_BY_ZERO"));

        mvc.perform(get("/api/history"))
                .andExpect(jsonPath("$.length()").value(0));
    }
}
