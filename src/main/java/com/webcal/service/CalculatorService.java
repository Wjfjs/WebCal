package com.webcal.service;

import com.webcal.engine.ExpressionParser;
import org.springframework.stereotype.Service;

@Service
public class CalculatorService {

    private final HistoryStore historyStore;

    public CalculatorService(HistoryStore historyStore) {
        this.historyStore = historyStore;
    }

    /** 계산에 성공한 경우에만 기록에 추가한다. 실패 시 {@code CalculationException} 이 전파된다. */
    public HistoryEntry calculate(String expression) {
        // ExpressionParser 는 상태를 가지므로 요청마다 새로 만든다.
        String result = new ExpressionParser().evaluate(expression).toPlainString();
        HistoryEntry entry = new HistoryEntry(expression, result);
        historyStore.add(entry);
        return entry;
    }
}
