package com.webcal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.webcal.engine.CalculationException;
import com.webcal.engine.ErrorCode;
import org.junit.jupiter.api.Test;

class CalculatorServiceTest {

    private final HistoryStore store = new HistoryStore();
    private final CalculatorService service = new CalculatorService(store);

    @Test
    void returnsExpressionAndResult() {
        assertThat(service.calculate("1+2*3")).isEqualTo(new HistoryEntry("1+2*3", "7"));
    }

    // 테스트 13
    @Test
    void recordsSuccessfulCalculations() {
        service.calculate("1+1");

        assertThat(store.findAll()).containsExactly(new HistoryEntry("1+1", "2"));
    }

    @Test
    void doesNotRecordFailedCalculations() {
        assertThatThrownBy(() -> service.calculate("1/0"))
                .isInstanceOfSatisfying(CalculationException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ErrorCode.DIVISION_BY_ZERO));

        assertThat(store.findAll()).isEmpty();
    }

    @Test
    void usesTheSameResultFormatAsTheEngine() {
        assertThat(service.calculate("0.1+0.2").result()).isEqualTo("0.3");
        assertThat(service.calculate("100*1").result()).isEqualTo("100");
    }
}
