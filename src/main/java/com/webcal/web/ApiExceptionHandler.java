package com.webcal.web;

import com.webcal.engine.CalculationException;
import com.webcal.engine.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    static final String INVALID_REQUEST = "INVALID_REQUEST";

    @ExceptionHandler(CalculationException.class)
    public ResponseEntity<ErrorResponse> handleCalculation(CalculationException e) {
        ErrorCode code = e.getCode();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(code.name(), messageOf(code)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(INVALID_REQUEST, "요청 형식이 올바르지 않습니다."));
    }

    private static String messageOf(ErrorCode code) {
        return switch (code) {
            case EMPTY_EXPRESSION -> "식을 입력해 주세요.";
            case INVALID_CHARACTER -> "사용할 수 없는 문자가 포함되어 있습니다.";
            case SYNTAX_ERROR -> "식이 올바르지 않습니다.";
            case DIVISION_BY_ZERO -> "0으로 나눌 수 없습니다.";
            case EXPRESSION_TOO_LONG -> "식은 200자를 넘을 수 없습니다.";
        };
    }
}
