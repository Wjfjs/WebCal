package com.webcal.engine;

public class CalculationException extends RuntimeException {

    private final ErrorCode code;

    public CalculationException(ErrorCode code) {
        super(code.name());
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
