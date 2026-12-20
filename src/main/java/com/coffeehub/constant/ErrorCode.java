package com.coffeehub.constant;

/** The {@code code} member of every error body (api-contract.md section 2). */
public interface ErrorCode {
    String VALIDATION_FAILED = "VALIDATION_FAILED";
    String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    String UNAUTHENTICATED = "UNAUTHENTICATED";
    String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
    String ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
    String CSRF_INVALID = "CSRF_INVALID";
    String ACCESS_DENIED = "ACCESS_DENIED";
    String BRANCH_NOT_ALLOWED = "BRANCH_NOT_ALLOWED";
    String NOT_FOUND = "NOT_FOUND";
    String INTERNAL_ERROR = "INTERNAL_ERROR";

    /** Not listed in the contract: Spring MVC rejects the request before any controller runs. */
    String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
    String NOT_ACCEPTABLE = "NOT_ACCEPTABLE";
}
