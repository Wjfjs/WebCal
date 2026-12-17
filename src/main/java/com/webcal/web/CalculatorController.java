package com.webcal.web;

import com.webcal.service.CalculatorService;
import com.webcal.service.HistoryEntry;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CalculatorController {

    private final CalculatorService calculatorService;

    public CalculatorController(CalculatorService calculatorService) {
        this.calculatorService = calculatorService;
    }

    @PostMapping("/calculate")
    public HistoryEntry calculate(@RequestBody CalculateRequest request) {
        return calculatorService.calculate(request.expression());
    }
}
