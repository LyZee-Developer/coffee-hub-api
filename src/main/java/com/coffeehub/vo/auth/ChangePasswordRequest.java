package com.coffeehub.vo.auth;

import com.coffeehub.constant.AuthConstant;
import jakarta.validation.constraints.NotBlank;
import com.coffeehub.vo.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Size;

/** Passwords are never trimmed and never printed. */
public record ChangePasswordRequest(
        @NotBlank(message = AuthConstant.CURRENT_PASSWORD_REQUIRED)
        @Size(max = 128, message = AuthConstant.CURRENT_PASSWORD_TOO_LONG) String currentPassword,
        @NotBlank(message = AuthConstant.NEW_PASSWORD_REQUIRED)
        @Size(min = 8, message = AuthConstant.NEW_PASSWORD_LENGTH)
        @MaxUtf8Bytes(value = 72, message = AuthConstant.PASSWORD_TOO_LONG_BYTES) String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
