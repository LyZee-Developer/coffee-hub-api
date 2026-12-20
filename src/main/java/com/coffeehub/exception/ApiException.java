package com.coffeehub.exception;

import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A business-rule failure that maps to a fixed status and error {@code code}. */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** Extra members for the problem body (for example {@code lockedUntil}). */
    public Map<String, Object> getProperties() {
        return Map.of();
    }
}
