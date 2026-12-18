package kz.kaspi.pricing.exception;

/**
 * Доменное исключение при невозможности выполнить расчет тарифа или резервирование бонусов.
 */
public class PricingEvaluationException extends RuntimeException {

    private final String errorCode;

    public PricingEvaluationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public PricingEvaluationException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
