package com.coffeehub.exception;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.constant.ErrorCode;
import java.time.Instant;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AccountLockedException extends ApiException {

    private final Instant lockedUntil;

    public AccountLockedException(Instant lockedUntil) {
        super(HttpStatus.UNAUTHORIZED, ErrorCode.ACCOUNT_LOCKED, AuthConstant.DETAIL_ACCOUNT_LOCKED);
        this.lockedUntil = lockedUntil;
    }

    @Override
    public Map<String, Object> getProperties() {
        return Map.of("lockedUntil", lockedUntil.toString());
    }
}
