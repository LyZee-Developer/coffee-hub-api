package com.coffeehub.exception;

import com.coffeehub.dto.ApiResponse.FieldErrorItem;
import java.util.List;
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

    /** The fields to mark in the form ({@code errors} of the response); empty when the error is not about a field. */
    public List<FieldErrorItem> getFieldErrors() {
        return List.of();
    }

    /** Extra facts for the client ({@code data} of the error response), e.g. {@code lockedUntil}; null when none. */
    public Object getData() {
        return null;
    }
}
