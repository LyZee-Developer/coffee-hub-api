package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

public class PasswordChangeRequiredException extends ApiException {

    public PasswordChangeRequiredException() {
        super(HttpStatus.FORBIDDEN, ErrorCode.PASSWORD_CHANGE_REQUIRED, AuthConstant.DETAIL_PASSWORD_CHANGE_REQUIRED);
    }
}
