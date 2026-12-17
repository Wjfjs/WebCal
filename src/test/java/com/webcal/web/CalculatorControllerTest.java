package com.webcal.web;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.webcal.engine.CalculationException;
import com.webcal.engine.ErrorCode;
import com.webcal.service.CalculatorService;
import com.webcal.service.HistoryEntry;
import com.webcal.service.HistoryStore;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({CalculatorController.class, HistoryController.class})
class CalculatorControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CalculatorService calculatorService;

    @MockitoBean
    HistoryStore historyStore;

    // 테스트 11
    @Test
    void calculateReturnsExpressionAndResult() throws Exception {
        given(calculatorService.calculate("1+2")).willReturn(new HistoryEntry("1+2", "3"));

        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expression\":\"1+2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expression").value("1+2"))
                .andExpect(jsonPath("$.result").value("3"));
    }

    // 테스트 12
    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void calculateMapsEveryErrorCodeTo400(ErrorCode code) throws Exception {
        given(calculatorService.calculate("x")).willThrow(new CalculationException(code));

        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expression\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code.name()))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void divisionByZeroMessageIsInKorean() throws Exception {
        given(calculatorService.calculate("1/0"))
                .willThrow(new CalculationException(ErrorCode.DIVISION_BY_ZERO));

        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"expression\":\"1/0\"}"))
                .andExpect(jsonPath("$.message").value("0으로 나눌 수 없습니다."));
    }

    @Test
    void missingExpressionFieldIsTreatedAsEmptyExpression() throws Exception {
        given(calculatorService.calculate(null))
                .willThrow(new CalculationException(ErrorCode.EMPTY_EXPRESSION));

        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_EXPRESSION"));
    }

    @Test
    void malformedJsonReturnsInvalidRequest() throws Exception {
        mvc.perform(post("/api/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    // 테스트 14
    @Test
    void historyReturnsEntriesInStoreOrder() throws Exception {
        given(historyStore.findAll()).willReturn(List.of(
                new HistoryEntry("2+2", "4"),
                new HistoryEntry("1+1", "2")));

        mvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].expression").value("2+2"))
                .andExpect(jsonPath("$[0].result").value("4"))
                .andExpect(jsonPath("$[1].expression").value("1+1"));
    }

    // 테스트 16
    @Test
    void deleteHistoryClearsAndReturns204() throws Exception {
        mvc.perform(delete("/api/history"))
                .andExpect(status().isNoContent());

        verify(historyStore).clear();
    }
}
