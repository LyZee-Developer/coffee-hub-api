package com.coffeehub.exception;

import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.ApiResponse.FieldErrorItem;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String MESSAGE_UNEXPECTED = "Something went wrong. Please try again.";
    private static final String MESSAGE_UNAUTHENTICATED = "Authentication is required.";

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Object>> handleApiException(ApiException ex) {
        return respond(ex.getStatus(), ApiResponse.error(ex.getCode(), ex.getMessage(), ex.getFieldErrors(), ex.getData()));
    }

    @ExceptionHandler(AuthenticationServiceException.class)
    public ResponseEntity<ApiResponse<Object>> handleAuthenticationService(AuthenticationServiceException ex,
            HttpServletRequest request) {
        log.error("Authentication could not be processed on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, error(ErrorCode.INTERNAL_ERROR, MESSAGE_UNEXPECTED));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Object>> handleAuthentication(AuthenticationException ex) {
        return respond(HttpStatus.UNAUTHORIZED, error(ErrorCode.UNAUTHENTICATED, MESSAGE_UNAUTHENTICATED));
    }

    @ExceptionHandler(CsrfException.class)
    public ResponseEntity<ApiResponse<Object>> handleCsrf(CsrfException ex) {
        return respond(HttpStatus.FORBIDDEN, error(ErrorCode.CSRF_INVALID,
                "The request could not be verified. Reload the page and try again."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(AccessDeniedException ex) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return respond(HttpStatus.UNAUTHORIZED, error(ErrorCode.UNAUTHENTICATED, MESSAGE_UNAUTHENTICATED));
        }
        return respond(HttpStatus.FORBIDDEN, error(ErrorCode.ACCESS_DENIED, "You do not have permission to do this."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, error(ErrorCode.INTERNAL_ERROR, MESSAGE_UNEXPECTED));
    }

    // Spring MVC's own exceptions (ResponseEntityExceptionHandler) ---------------------------------

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            // A value that could not even be converted (e.g. size=abc) has a framework message: keep it generic.
            String message = error.isBindingFailure() ? "Invalid value." : messageOf(error);
            errors.add(new FieldErrorItem(error.getField(), message));
        }
        ex.getBindingResult().getGlobalErrors()
                .forEach(error -> errors.add(new FieldErrorItem(error.getObjectName(), messageOf(error))));
        return validationFailed(errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldErrorItem> errors = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> result.getResolvableErrors().forEach(error -> {
            String name = result.getMethodParameter().getParameterName();
            errors.add(new FieldErrorItem(name == null ? "request" : name, messageOf(error)));
        }));
        return validationFailed(errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, headers,
                error(ErrorCode.MALFORMED_REQUEST, "The request body is not valid."));
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, headers,
                error(ErrorCode.NOT_FOUND, "The requested resource was not found."));
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode statusCode,
            WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            String message = problem.getDetail() == null ? MESSAGE_UNEXPECTED : problem.getDetail();
            return respond(statusCode, headers, error(defaultCode(statusCode.value()), message));
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    // Helpers --------------------------------------------------------------------------------------

    private ResponseEntity<Object> validationFailed(List<FieldErrorItem> errors, HttpHeaders headers) {
        return respond(HttpStatus.BAD_REQUEST, headers,
                ApiResponse.error(ErrorCode.VALIDATION_FAILED, "Some fields are invalid.", errors, null));
    }

    private static ApiResponse<Object> error(String code, String message) {
        return ApiResponse.error(code, message, List.of(), null);
    }

    private static ResponseEntity<ApiResponse<Object>> respond(HttpStatusCode status, ApiResponse<Object> body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private static ResponseEntity<Object> respond(HttpStatusCode status, HttpHeaders headers, ApiResponse<Object> body) {
        HttpHeaders copy = new HttpHeaders(); // the incoming headers may be read-only
        copy.putAll(headers);
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(body, copy, status);
    }

    private static String messageOf(MessageSourceResolvable error) {
        return error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage();
    }

    private static String defaultCode(int status) {
        return switch (status) {
            case 400 -> ErrorCode.MALFORMED_REQUEST;
            case 401 -> ErrorCode.UNAUTHENTICATED;
            case 403 -> ErrorCode.ACCESS_DENIED;
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 406 -> ErrorCode.NOT_ACCEPTABLE;
            case 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> ErrorCode.INTERNAL_ERROR;
        };
    }
}
