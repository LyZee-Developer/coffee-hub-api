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

    @Override
    public List<FieldErrorItem> getFieldErrors() {
        return List.of(new FieldErrorItem(field, getMessage()));
    }
}
