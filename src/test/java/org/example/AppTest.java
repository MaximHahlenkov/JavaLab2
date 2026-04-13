package org.example;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvaluatorTest {

    private final App.Evaluator evaluator = new App.Evaluator();

    @Test
    @DisplayName("Простая арифметика и приоритеты")
    void testBasicArithmetic() {
        assertEquals(10.0, evaluator.evaluate("2 + 2 * 4"));
        assertEquals(1.0, evaluator.evaluate("(10 - 5) / 5"));
        assertEquals(8.0, evaluator.evaluate("2 ^ 3"));
    }

    @Test
    @DisplayName("Математические функции")
    void testFunctions() {
        assertEquals(0.0, evaluator.evaluate("sin(0)"), 0.001);
        assertEquals(4.0, evaluator.evaluate("sqrt(16)"));
        assertEquals(5.0, evaluator.evaluate("abs(-5)"));
    }

    @Test
    @DisplayName("Работа с переменными")
    void testVariables() {
        evaluator.getContext().setVariable("x", 10.0);
        assertEquals(20.0, evaluator.evaluate("x * 2"));
    }

    @Test
    @DisplayName("Обработка ошибок")
    void testErrors() {
        assertThrows(App.CalcException.class, () -> evaluator.evaluate("10 / 0"));
        assertThrows(App.CalcException.class, () -> evaluator.evaluate("(2 + 2"));
        assertThrows(App.CalcException.class, () -> evaluator.evaluate("y + 5"));
    }
}