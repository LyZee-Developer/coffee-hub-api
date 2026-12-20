package com.coffeehub.exception;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.constant.ErrorCode;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** 409: another branch of the business has this code, ignoring case (contract 4.3). Also names the field. */
public class BranchCodeTakenException extends ApiException {

    public BranchCodeTakenException() {
        super(HttpStatus.CONFLICT, ErrorCode.BRANCH_CODE_TAKEN, BranchConstant.CODE_TAKEN);
    }

    @Override
    public Map<String, Object> getProperties() {
        return Map.of("errors", List.of(Map.of("field", "code", "message", BranchConstant.CODE_TAKEN)));
    }
}
