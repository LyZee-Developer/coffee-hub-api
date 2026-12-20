package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

public class InvalidCurrentPasswordException extends ApiException {

    public InvalidCurrentPasswordException() {
        super(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_CURRENT_PASSWORD, AuthConstant.DETAIL_INVALID_CURRENT_PASSWORD);
    }
}
