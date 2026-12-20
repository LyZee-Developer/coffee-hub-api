package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

public class AccountDisabledException extends ApiException {

    public AccountDisabledException() {
        super(HttpStatus.UNAUTHORIZED, ErrorCode.ACCOUNT_DISABLED, AuthConstant.DETAIL_ACCOUNT_DISABLED);
    }
}
