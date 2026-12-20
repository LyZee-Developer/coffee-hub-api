package com.coffeehub.exception;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.constant.ErrorCode;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** 409 that also carries the field error on {@code email} (contract 3.4). */
public class EmailTakenException extends ApiException {

    public EmailTakenException() {
        super(HttpStatus.CONFLICT, ErrorCode.EMAIL_TAKEN, EmployeeConstant.EMAIL_TAKEN);
    }

    @Override
    public Map<String, Object> getProperties() {
        return Map.of("errors", List.of(Map.of("field", "email", "message", EmployeeConstant.EMAIL_TAKEN)));
    }
}
