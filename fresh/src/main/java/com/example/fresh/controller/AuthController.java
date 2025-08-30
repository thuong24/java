package com.example.fresh.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import com.example.fresh.controller.response.ApiResponse;
import com.example.fresh.controller.response.LoginResponse;
import com.example.fresh.dto.LoginUserDto;
import com.example.fresh.dto.RegisterUserDto;
import com.example.fresh.dto.request.VerifyRequest;
import com.example.fresh.service.IAuthentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final IAuthentication iAuthentication;

    @Value("https://localhost:7175/login")
    private String redirectUriBase;

    public AuthController(IAuthentication iAuthentication) {
        this.iAuthentication = iAuthentication;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginUserDto loginUserDto) {
        LoginResponse loginResponse = iAuthentication.login(loginUserDto);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginResponse);
    }

    @GetMapping("/oauth-login")
    public void oauthLogin(OAuth2AuthenticationToken authentication, HttpServletResponse response) throws IOException {
        try {
            String token = iAuthentication.handleOAuthLogin(authentication);
            response.sendRedirect(redirectUriBase + "?token=" + token);
        } catch (IllegalArgumentException e) {
            response.sendRedirect(redirectUriBase + "?error=" + e.getMessage());
        } catch (Exception e) {
            response.sendRedirect(redirectUriBase + "?error=OAuth login failed");
        }
    }


    @PostMapping("/register")
    public ResponseEntity<ApiResponse> signup(@RequestBody RegisterUserDto registerUserDto) {
        iAuthentication.signup(registerUserDto);
        ApiResponse apiResponse = new ApiResponse("Mã đã được gửi");
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse> verifyUser(@RequestBody VerifyRequest request) {
        iAuthentication.verifyUser(request.getEmail(), request.getVerificationCode());
        ApiResponse apiResponse = new ApiResponse("Tài khoản đã được xác minh thành công");
        return ResponseEntity.ok().body(apiResponse);
    }

    @GetMapping("/resend-code")
    public ResponseEntity<ApiResponse> resendVerificationCode(@RequestParam String email) {
        iAuthentication.resendVerificationCode(email);
        ApiResponse apiResponse = new ApiResponse("Mã xác minh được gửi lại");
        return ResponseEntity.ok().body(apiResponse);
    }

    @GetMapping("/reset-password-request")
    public ResponseEntity<ApiResponse> requestPasswordReset(@RequestParam String email) {
        iAuthentication.requestPasswordReset(email);
        ApiResponse apiResponse = new ApiResponse("Đã gửi email đặt lại mật khẩu");
        return ResponseEntity.ok().body(apiResponse);
    }

    @PutMapping("/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(@RequestParam String email, @RequestParam String verificationCode, @RequestParam String newPassword) {
        iAuthentication.resetPassword(email, verificationCode, newPassword);
        ApiResponse apiResponse = new ApiResponse("Đặt lại mật khẩu thành công");
        return ResponseEntity.ok().body(apiResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(@RequestHeader("Authorization") String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiResponse("Mã token không hợp lệ"));
        }
        String token = authorizationHeader.substring(7);
        iAuthentication.logout(token);
        return ResponseEntity.ok(new ApiResponse("Đăng xuất thành công"));
    }
}
