package com.coffeehub.exception;

import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

/** Missing, or belonging to another business: one answer for both, so ids of other tenants cannot be probed. */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException() {
        super(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "The requested resource was not found.");
    }
}
