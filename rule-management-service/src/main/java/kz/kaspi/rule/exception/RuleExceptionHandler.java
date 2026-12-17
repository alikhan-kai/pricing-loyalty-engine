package kz.kaspi.rule.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/**
 * Глобальный обработчик исключений сервиса управления правилами.
 */
@Slf4j
@RestControllerAdvice
public class RuleExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error", "INVALID_RULE_DEFINITION",
                        "message", ex.getMessage() != null ? ex.getMessage() : "Invalid rule payload",
                        "timestamp", Instant.now().toString()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleInternalError(Exception ex) {
        log.error("Unhandled exception in rule-management-service", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "RULE_SERVICE_ERROR",
                        "message", "Unable to process rule operation",
                        "timestamp", Instant.now().toString()
                ));
    }
}
