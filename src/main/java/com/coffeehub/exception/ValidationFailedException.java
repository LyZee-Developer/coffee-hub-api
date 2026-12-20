package com.coffeehub.exception;

import com.coffeehub.constant.ErrorCode;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A request rule that Bean Validation cannot express (needs the database or two fields): 400 with field errors. */
@Getter
public class ValidationFailedException extends ApiException {

    public record FieldIssue(String field, String message) {
    }

    private final List<FieldIssue> issues;

    public ValidationFailedException(List<FieldIssue> issues) {
        super(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Some fields are invalid.");
        this.issues = List.copyOf(issues);
    }

    public ValidationFailedException(String field, String message) {
        this(List.of(new FieldIssue(field, message)));
    }

    @Override
    public Map<String, Object> getProperties() {
        return Map.of("errors", issues.stream()
                .map(issue -> Map.of("field", issue.field(), "message", issue.message()))
                .toList());
    }
}
