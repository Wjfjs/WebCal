package com.webcal.engine;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * 재귀 하강 파서. 인스턴스는 호출마다 상태를 초기화하므로 스레드 간 공유하지 않는다.
 *
 * <pre>
 * expr    := term (('+' | '-') term)*
 * term    := unary (('*' | '/' | '%') unary)*
 * unary   := '-' unary | '+' unary | primary
 * primary := NUMBER | '(' expr ')'
 * </pre>
 */
public class ExpressionParser {

    static final int MAX_LENGTH = 200;
    static final int MAX_DEPTH = 50;
    private static final MathContext DIVISION_CONTEXT = new MathContext(20);
    private static final String ALLOWED = "0123456789.+-*/%() ";

    private String text;
    private int pos;
    private int depth;

    public BigDecimal evaluate(String expression) {
        validate(expression);
        this.text = expression;
        this.pos = 0;
        this.depth = 0;

        BigDecimal value = expr();
        skipSpaces();
        if (pos < text.length()) {
            throw error(ErrorCode.SYNTAX_ERROR);
        }
        return value.stripTrailingZeros();
    }

    private static void validate(String expression) {
        if (expression == null || expression.isBlank()) {
            throw error(ErrorCode.EMPTY_EXPRESSION);
        }
        if (expression.length() > MAX_LENGTH) {
            throw error(ErrorCode.EXPRESSION_TOO_LONG);
        }
        for (int i = 0; i < expression.length(); i++) {
            if (ALLOWED.indexOf(expression.charAt(i)) < 0) {
                throw error(ErrorCode.INVALID_CHARACTER);
            }
        }
    }

    private BigDecimal expr() {
        BigDecimal value = term();
        while (true) {
            if (accept('+')) {
                value = value.add(term());
            } else if (accept('-')) {
                value = value.subtract(term());
            } else {
                return value;
            }
        }
    }

    private BigDecimal term() {
        BigDecimal value = unary();
        while (true) {
            if (accept('*')) {
                value = value.multiply(unary());
            } else if (accept('/')) {
                value = value.divide(nonZero(unary()), DIVISION_CONTEXT);
            } else if (accept('%')) {
                value = value.remainder(nonZero(unary()));
            } else {
                return value;
            }
        }
    }

    private BigDecimal unary() {
        if (accept('-')) {
            return unary().negate();
        }
        if (accept('+')) {
            return unary();
        }
        return primary();
    }

    private BigDecimal primary() {
        if (accept('(')) {
            if (++depth > MAX_DEPTH) {
                throw error(ErrorCode.SYNTAX_ERROR);
            }
            BigDecimal value = expr();
            if (!accept(')')) {
                throw error(ErrorCode.SYNTAX_ERROR);
            }
            depth--;
            return value;
        }
        return number();
    }

    private BigDecimal number() {
        skipSpaces();
        int start = pos;
        while (pos < text.length()
                && (Character.isDigit(text.charAt(pos)) || text.charAt(pos) == '.')) {
            pos++;
        }
        try {
            return new BigDecimal(text.substring(start, pos));
        } catch (NumberFormatException e) { // "", ".", "1.2.3"
            throw error(ErrorCode.SYNTAX_ERROR);
        }
    }

    private static BigDecimal nonZero(BigDecimal divisor) {
        if (divisor.signum() == 0) {
            throw error(ErrorCode.DIVISION_BY_ZERO);
        }
        return divisor;
    }

    private boolean accept(char c) {
        skipSpaces();
        if (pos < text.length() && text.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void skipSpaces() {
        while (pos < text.length() && text.charAt(pos) == ' ') {
            pos++;
        }
    }

    private static CalculationException error(ErrorCode code) {
        return new CalculationException(code);
    }
}
