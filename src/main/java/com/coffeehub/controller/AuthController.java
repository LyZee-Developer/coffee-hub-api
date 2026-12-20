package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.exception.AccountLockedException;
import com.coffeehub.security.AuthCookieService;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.AuthService;
import com.coffeehub.service.AuthService.IssuedSession;
import com.coffeehub.vo.auth.ChangePasswordRequest;
import com.coffeehub.vo.auth.CurrentBranchRequest;
import com.coffeehub.vo.auth.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService cookies;

    @PostMapping(ApiUrlConstant.AUTH_LOGIN)
    public ResponseEntity<SessionResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        IssuedSession issued = authService.login(request);
        cookies.writeNewSession(httpResponse, issued.token());
        cookies.rotateCsrfToken(httpRequest, httpResponse);
        return ResponseEntity.ok(issued.session());
    }

    @GetMapping(ApiUrlConstant.AUTH_ME)
    public SessionResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return authService.currentSession(user);
    }

    @PutMapping(ApiUrlConstant.AUTH_CURRENT_BRANCH)
    public ResponseEntity<SessionResponse> currentBranch(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CurrentBranchRequest request, HttpServletResponse httpResponse) {
        IssuedSession issued = authService.switchBranch(user, request.branchId());
        cookies.writeSession(httpResponse, issued.token(), issued.expiresAt());
        return ResponseEntity.ok(issued.session());
    }

    /** A lock ends this session too: the cookie is cleared before the 401 is produced. */
    @PutMapping(ApiUrlConstant.AUTH_PASSWORD)
    public ResponseEntity<SessionResponse> changePassword(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request, HttpServletResponse httpResponse) {
        IssuedSession issued;
        try {
            issued = authService.changePassword(user, request);
        } catch (AccountLockedException ex) {
            cookies.clearSession(httpResponse);
            throw ex;
        }
        cookies.writeSession(httpResponse, issued.token(), issued.expiresAt());
        return ResponseEntity.ok(issued.session());
    }

    @PostMapping(ApiUrlConstant.AUTH_LOGOUT)
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        cookies.clearSession(httpResponse);
        cookies.clearCsrfToken(httpRequest, httpResponse);
        return ResponseEntity.noContent().build();
    }
}
