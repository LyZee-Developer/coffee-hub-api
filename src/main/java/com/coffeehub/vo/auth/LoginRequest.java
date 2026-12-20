package com.coffeehub.vo.auth;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = AuthConstant.EMAIL_REQUIRED)
        @Email(message = AuthConstant.EMAIL_INVALID)
        @Size(max = 254, message = AuthConstant.EMAIL_INVALID) String email,
        @NotBlank(message = AuthConstant.PASSWORD_REQUIRED)
        @Size(max = 128, message = "Password is too long.") String password) {

    /** Surrounding spaces of the email are ignored (contract 4.1); the password is never trimmed. */
    public LoginRequest {
        email = StringUtils.strip(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[]"; // never print credentials
    }
}
