package com.coffeehub.controller;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.dto.ApiResponse;
import com.coffeehub.dto.UserAccountSummary;
import com.coffeehub.service.UserAccountService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Logins to pick from. Apart from {@link UserAccountController}, whose URL is the login of one employee. */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.USER_ACCOUNTS)
public class UserAccountOptionController {

    private final UserAccountService userAccountService;

    @GetMapping("/options")
    public ResponseEntity<ApiResponse<List<UserAccountSummary>>> options() {
        return ResponseEntity.ok(ApiResponse.success(userAccountService.findOptions()));
    }
}
