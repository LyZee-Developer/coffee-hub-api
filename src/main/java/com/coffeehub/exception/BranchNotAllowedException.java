package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

/** Not assigned, inactive, unknown or another business's branch: one answer for all of them. */
public class BranchNotAllowedException extends ApiException {

    public BranchNotAllowedException() {
        super(HttpStatus.FORBIDDEN, ErrorCode.BRANCH_NOT_ALLOWED, AuthConstant.DETAIL_BRANCH_NOT_ALLOWED);
    }
}
