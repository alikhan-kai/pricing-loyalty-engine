package kz.kaspi.rule.validation;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Валидатор безопасности и синтаксиса MVEL-выражений динамических правил.
 * Блокирует потенциально опасные вызовы JVM (Runtime, System, ProcessBuilder и т.д.).
 */
@Component
public class RuleExpressionValidator {

    private static final int MAX_EXPRESSION_LENGTH = 512;

    private static final List<String> FORBIDDEN_TOKENS = List.of(
            "Runtime",
            "ProcessBuilder",
            "System.exit",
            "Class.forName",
            "getClass()",
            "Thread",
            "java.io.",
            "java.nio."
    );

    public void validate(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("Rule condition expression must not be blank");
        }
        if (expression.length() > MAX_EXPRESSION_LENGTH) {
            throw new IllegalArgumentException("Rule condition expression exceeds max length of " + MAX_EXPRESSION_LENGTH);
        }
        for (String forbidden : FORBIDDEN_TOKENS) {
            if (expression.contains(forbidden)) {
                throw new IllegalArgumentException("Rule expression contains forbidden token: " + forbidden);
            }
        }
    }
}
