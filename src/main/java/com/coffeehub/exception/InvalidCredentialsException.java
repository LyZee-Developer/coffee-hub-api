package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

/** Unknown username or wrong password: the same answer for both. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, AuthConstant.DETAIL_INVALID_CREDENTIALS);
    }
}
