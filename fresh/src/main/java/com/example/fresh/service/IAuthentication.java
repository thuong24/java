package com.example.fresh.service;


import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import com.example.fresh.controller.response.LoginResponse;
import com.example.fresh.dto.LoginUserDto;
import com.example.fresh.dto.RegisterUserDto;
import com.example.fresh.entity.User;

public interface IAuthentication {
    LoginResponse login(LoginUserDto loginUserDto);

    void logout(String token);

    User signup(RegisterUserDto registerUserDto);

    void verifyUser(String email, String verificationCode);

    void resendVerificationCode(String email);

    void requestPasswordReset(String email);

    void resetPassword(String email, String verificationCode, String newPassword);

    String handleOAuthLogin(OAuth2AuthenticationToken authentication);

}
