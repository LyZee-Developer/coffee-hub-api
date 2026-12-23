package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.SessionResponse;
import com.coffeehub.service.AuthService;
import com.coffeehub.vo.auth.LoginRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.AUTH)
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<SessionResponse>> login(@Valid @RequestBody LoginRequest request) {
        SessionResponse session = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(session));
    }
}
