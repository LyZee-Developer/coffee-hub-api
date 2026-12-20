package com.coffeehub.exception;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.constant.ErrorCode;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** 409: another branch of the business has this name, ignoring case (contract 4.3). Also names the field. */
public class BranchNameTakenException extends ApiException {

    public BranchNameTakenException() {
        super(HttpStatus.CONFLICT, ErrorCode.BRANCH_NAME_TAKEN, BranchConstant.NAME_TAKEN);
    }

    @Override
    public Map<String, Object> getProperties() {
        return Map.of("errors", List.of(Map.of("field", "name", "message", BranchConstant.NAME_TAKEN)));
    }
}
