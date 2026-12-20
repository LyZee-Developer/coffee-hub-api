package com.coffeehub.vo.auth;

import com.coffeehub.constant.AuthConstant;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = AuthConstant.USERNAME_REQUIRED)
        // "^$|" lets an empty value through the pattern, so an empty username gets only the "Enter your username."
        // message and not the format message as well.
        @Pattern(regexp = "^$|" + AuthConstant.USERNAME_REGEX, message = AuthConstant.USERNAME_INVALID) String username,
        @NotBlank(message = AuthConstant.PASSWORD_REQUIRED)
        @Size(max = 128, message = AuthConstant.PASSWORD_TOO_LONG) String password) {

    /** Surrounding spaces of the username are ignored (contract); the password is never trimmed. */
    public LoginRequest {
        username = StringUtils.strip(username);
    }

    @Override
    public String toString() {
        return "LoginRequest[]"; // never print credentials
    }
}
