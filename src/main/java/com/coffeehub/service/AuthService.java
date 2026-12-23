package com.coffeehub.service;

import com.coffeehub.dto.SessionResponse;
import com.coffeehub.vo.auth.LoginRequest;

public interface AuthService {

    SessionResponse login(LoginRequest request);
}
