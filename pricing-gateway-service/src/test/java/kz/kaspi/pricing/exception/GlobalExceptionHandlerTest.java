package kz.kaspi.pricing.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Тестирование глобального обработчика ошибок GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("Обработка доменного исключения PricingEvaluationException возвращает 422")
    void testHandlePricingEvaluationException() {
        PricingEvaluationException ex = new PricingEvaluationException("MERCHANT_INACTIVE", "Merchant is blocked");

        var response = handler.handlePricingEvaluationException(ex);

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("MERCHANT_INACTIVE", response.getBody().get("error"));
        assertEquals("Merchant is blocked", response.getBody().get("message"));
    }

    @Test
    @DisplayName("Обработка IllegalArgumentException возвращает 400")
    void testHandleIllegalArgument() {
        var response = handler.handleIllegalArgument(new IllegalArgumentException("Negative amount"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_REQUEST", response.getBody().get("error"));
    }

    @Test
    @DisplayName("Неожиданное исключение скрывает внутренние детали и возвращает 500")
    void testHandleUnexpectedException() {
        var response = handler.handleUnexpectedException(new RuntimeException("Sensitive DB details"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().get("error"));
    }
}
