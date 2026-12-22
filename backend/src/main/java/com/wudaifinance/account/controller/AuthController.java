package com.wudaifinance.account.controller;

import com.wudaifinance.account.dto.EmailTokenRequest;
import com.wudaifinance.account.dto.LoginRequest;
import com.wudaifinance.account.dto.RegisterRequest;
import com.wudaifinance.account.dto.TokenResponse;
import com.wudaifinance.account.dto.UpdateProfileRequest;
import com.wudaifinance.account.dto.UserResponse;
import com.wudaifinance.account.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "账号", description = "注册、登录和个人资料")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        auth.register(request, http.getRemoteAddr());
    }

    @SecurityRequirements
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return auth.login(request, http.getRemoteAddr());
    }

    @SecurityRequirements
    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody EmailTokenRequest request) {
        auth.verify(request.token());
    }

    @SecurityRequirements
    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@Valid @RequestBody EmailTokenRequest request) {
        auth.unsubscribe(request.token());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendVerification() {
        auth.resendVerification();
    }

    @GetMapping("/me")
    public UserResponse me() {
        return auth.me();
    }

    @PutMapping("/me")
    public UserResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return auth.updateProfile(request);
    }
}
