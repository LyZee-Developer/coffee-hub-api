package com.coffeehub.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private String status;
    private String message;
    private Instant timestamp;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String code;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<FieldErrorItem> errors;
    private T data;

    public static final String SUCCESS = "success";
    public static final String ERROR = "error";

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldErrorItem {
        private String field;
        private String message;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(SUCCESS, "Successfully", now(), null, null, data);
    }

    public static <T> ApiResponse<T> error(T data) {
        return new ApiResponse<>(SUCCESS, "fail", now(), null, null, data);
    }

    public static ApiResponse<Object> error(String code, String message, List<FieldErrorItem> errors, Object data) {
        return new ApiResponse<>(ERROR, message, now(), code, List.copyOf(errors), data);
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
