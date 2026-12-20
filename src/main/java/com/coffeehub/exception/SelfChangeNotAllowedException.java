package com.coffeehub.exception;

import com.coffeehub.constant.EmployeeConstant;
import com.coffeehub.constant.ErrorCode;
import org.springframework.http.HttpStatus;

/** The signed-in owner's own record, or any OWNER record, cannot take this change (requirements B1, B3). */
public class SelfChangeNotAllowedException extends ApiException {

    public SelfChangeNotAllowedException() {
        super(HttpStatus.CONFLICT, ErrorCode.SELF_CHANGE_NOT_ALLOWED, EmployeeConstant.DETAIL_SELF_CHANGE);
    }
}
