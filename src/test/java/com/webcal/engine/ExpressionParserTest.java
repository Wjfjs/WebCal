package com.webcal.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ExpressionParserTest {

    private static String calc(String expression) {
        return new ExpressionParser().evaluate(expression).toPlainString();
    }

    // 테스트 1
    @ParameterizedTest
    @CsvSource({"1+2,3"})
    void addition(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 2: 우선순위
    @ParameterizedTest
    @CsvSource({"2*3+4,10", "4+2*3,10", "10-2-3,5", "2*3*4,24"})
    void respectsPrecedenceAndLeftAssociativity(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 3: 괄호
    @ParameterizedTest
    @CsvSource({"(1+2)*3,9", "2*(3+4),14", "((1+2))*(3),9"})
    void parentheses(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 5: 소수 (부동소수 오차 없음, 불필요한 0 제거)
    @ParameterizedTest
    @CsvSource({"0.1+0.2,0.3", "1.5*2,3", "0.5+0.5,1", "100*1,100", ".5+.5,1", "0*5,0"})
    void decimals(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 6: 나눗셈
    @ParameterizedTest
    @CsvSource({"10/4,2.5", "8/2,4", "1/3,0.33333333333333333333", "2/3,0.66666666666666666667"})
    void division(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 7: 나머지
    @ParameterizedTest
    @CsvSource({"10%3,1", "10%5,0", "7.5%2,1.5", "2+10%4*3,8"})
    void modulo(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }

    // 테스트 8
    @ParameterizedTest
    @CsvSource({"1/0", "5%0", "1/(2-2)", "1/0.0"})
    void divisionByZero(String expression) {
        assertError(expression, ErrorCode.DIVISION_BY_ZERO);
    }

    // 테스트 9
    @ParameterizedTest
    @CsvSource({"(1+2", "1++", "*3", "()", "1 2", "1+", ")", "1)", "1.2.3", "."})
    void syntaxError(String expression) {
        assertError(expression, ErrorCode.SYNTAX_ERROR);
    }

    @Test
    void nestingDeeperThan50IsSyntaxError() {
        assertError("(".repeat(51) + "1" + ")".repeat(51), ErrorCode.SYNTAX_ERROR);
        assertThat(calc("(".repeat(50) + "1" + ")".repeat(50))).isEqualTo("1");
    }

    // 테스트 10
    @ParameterizedTest
    @CsvSource({"1+a", "1$2", "2^3", "'1,5'"})
    void invalidCharacter(String expression) {
        assertError(expression, ErrorCode.INVALID_CHARACTER);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void emptyExpression(String expression) {
        assertError(expression, ErrorCode.EMPTY_EXPRESSION);
    }

    @Test
    void expressionLongerThan200IsRejected() {
        assertError("1+".repeat(100) + "1", ErrorCode.EXPRESSION_TOO_LONG); // 201자
        assertThat(calc("1+".repeat(99) + "1")).isEqualTo("100");           // 199자
    }

    @Test
    void whitespaceIsIgnored() {
        assertThat(calc(" 1 + 2 ")).isEqualTo("3");
    }

    private static void assertError(String expression, ErrorCode expected) {
        assertThatThrownBy(() -> new ExpressionParser().evaluate(expression))
                .isInstanceOf(CalculationException.class)
                .extracting(e -> ((CalculationException) e).getCode())
                .isEqualTo(expected);
    }

    // 테스트 4: 단항 음수
    @ParameterizedTest
    @CsvSource({"-5+2,-3", "3*-2,-6", "-(1+2),-3", "--2,2"})
    void unaryMinus(String expression, String expected) {
        assertThat(calc(expression)).isEqualTo(expected);
    }
}
