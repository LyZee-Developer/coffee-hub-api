package com.coffeehub.exception;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.ApiResponse.FieldErrorItem;
import java.util.List;
import org.springframework.http.HttpStatus;

/** A request rule that Bean Validation cannot express (needs the database or two fields): 400 with field errors. */
public class ValidationFailedException extends ApiException {

    private final List<FieldErrorItem> issues;

    public ValidationFailedException(List<FieldErrorItem> issues) {
        super(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Some fields are invalid.");
        this.issues = List.copyOf(issues);
    }

    public ValidationFailedException(String field, String message) {
        this(List.of(new FieldErrorItem(field, message)));
    }

    @Override
    public List<FieldErrorItem> getFieldErrors() {
        return issues;
    }
}
