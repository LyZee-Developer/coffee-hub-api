package com.coffeehub.exception;

import com.coffeehub.dto.ApiResponse.FieldErrorItem;
import java.util.List;
import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {
    private final String field;

    public ConflictException(String code, String field, String message) {
        super(HttpStatus.CONFLICT, code, message);
        this.field = field;
    }

    /** A conflict that is not about one form field: {@code errors} is empty. */
    public ConflictException(String code, String message) {
        this(code, null, message);
    }

    @Override
    public List<FieldErrorItem> getFieldErrors() {
        if (field == null) {
            return List.of();
        }
        return List.of(new FieldErrorItem(field, getMessage()));
    }
}
