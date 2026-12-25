package com.xtensus.passosyf.gmp.shared.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Violation d'une règle de gestion, renvoyée au client au format RFC 7807
 * avec un code métier stable (par ex. {@code GMP-CONTRAT-001}).
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public BusinessException(String code, String message) {
        this(code, message, HttpStatus.UNPROCESSABLE_CONTENT);
    }

    public BusinessException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }
}
