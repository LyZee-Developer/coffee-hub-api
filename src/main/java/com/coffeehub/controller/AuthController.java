package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.security.AuthCookieService;
import com.coffeehub.security.AuthenticatedUser;
import com.coffeehub.service.AuthService;
import com.coffeehub.service.AuthService.IssuedSession;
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
    public ResponseEntity<ApiResponse<SessionResponse>> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        IssuedSession issued = authService.login(request);
        cookies.writeNewSession(httpResponse, issued.token());
        cookies.rotateCsrfToken(httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success(issued.session()));
    }

    @GetMapping(ApiUrlConstant.AUTH_ME)
    public ResponseEntity<ApiResponse<SessionResponse>> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(authService.currentSession(user)));
    }

    @PutMapping(ApiUrlConstant.AUTH_CURRENT_BRANCH)
    public ResponseEntity<ApiResponse<SessionResponse>> currentBranch(@AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CurrentBranchRequest request, HttpServletResponse httpResponse) {
        IssuedSession issued = authService.switchBranch(user, request.branchId());
        cookies.writeSession(httpResponse, issued.token(), issued.expiresAt());
        return ResponseEntity.ok(ApiResponse.success(issued.session()));
    }

    @PostMapping(ApiUrlConstant.AUTH_LOGOUT)
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        cookies.clearSession(httpResponse);
        cookies.clearCsrfToken(httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
