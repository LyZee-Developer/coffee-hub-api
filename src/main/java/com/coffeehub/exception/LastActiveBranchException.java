package com.coffeehub.exception;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

/** 409: the only active branch of the business cannot be deactivated (contract 4.5, assumption C4). */
public class LastActiveBranchException extends ApiException {

    public LastActiveBranchException() {
        super(HttpStatus.CONFLICT, ErrorCode.LAST_ACTIVE_BRANCH, BranchConstant.LAST_ACTIVE_BRANCH);
    }
}
