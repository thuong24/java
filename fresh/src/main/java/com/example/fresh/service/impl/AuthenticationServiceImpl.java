package com.example.fresh.service.impl;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import com.example.fresh.controller.advice.AuthException;
import com.example.fresh.controller.response.LoginResponse;
import com.example.fresh.dto.LoginUserDto;
import com.example.fresh.dto.RegisterUserDto;
import com.example.fresh.entity.Role;
import com.example.fresh.entity.User;
import com.example.fresh.entity.UserRole;
import com.example.fresh.repository.IRoleRepository;
import com.example.fresh.repository.IUserRepository;
import com.example.fresh.security.jwt.CustomUserDetails;
import com.example.fresh.security.jwt.JwtService;
import com.example.fresh.security.jwt.TokenBlacklistService;
import com.example.fresh.service.IAuthentication;
import jakarta.mail.MessagingException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.example.fresh.utils.IEmailService;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class AuthenticationServiceImpl implements IAuthentication {

    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final IUserRepository iUserRepository;
    private final IRoleRepository iRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final IEmailService emailService;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthenticationServiceImpl(JwtService jwtService, AuthenticationManager authenticationManager, IUserRepository iUserRepository, IRoleRepository iRoleRepository, PasswordEncoder passwordEncoder, IEmailService emailService, TokenBlacklistService tokenBlacklistService) {
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.iUserRepository = iUserRepository;
        this.iRoleRepository = iRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Override
    public LoginResponse login(LoginUserDto loginUserDto) {
        validateLoginCredentials(loginUserDto);

        Authentication authentication = authenticateUser(loginUserDto);
        CustomUserDetails customUserDetails = (CustomUserDetails) authentication.getPrincipal();
        verifyAccountStatus(customUserDetails);

        String token = jwtService.generateToken(customUserDetails);
        return new LoginResponse(token, jwtService.getExpirationTime());
    }

    @Override
    public void logout(String token) {
        tokenBlacklistService.blacklistToken(token);
        SecurityContextHolder.clearContext();
    }

    @Override
    public User signup(RegisterUserDto registerUserDto) {
        checkIfUserExists(registerUserDto);

        User newUser = createNewUser(registerUserDto);
        String verificationCode = generateVerificationCode();
        newUser.setVerificationCode(verificationCode);
        newUser.setVerificationCodeExpiresAt(LocalDateTime.now().plusHours(1));

        iUserRepository.save(newUser);
        sendVerificationEmail(newUser);

        return newUser;
    }

    @Override
    public void verifyUser(String email, String verificationCode) {
        User user = getUserByEmailOrThrow(email);
        validateVerificationCode(user, verificationCode);
        enableUserAccount(user);
    }

    @Override
    public void resendVerificationCode(String email) {
        User user = getUserByEmailOrThrow(email);
        if (user.isEnabled()) {
            throw new RuntimeException("Tài khoản đã được xác minh");
        }
        String verificationCode = generateVerificationCode();
        user.setVerificationCode(verificationCode);
        user.setVerificationCodeExpiresAt(LocalDateTime.now().plusHours(1));
        sendVerificationEmail(user);
        iUserRepository.save(user);
    }

    @Override
    public void requestPasswordReset(String email) {
        User user = getUserByEmailOrThrow(email);
        String verificationCode = generateVerificationCode();
        user.setVerificationCode(verificationCode);
        user.setVerificationCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
        sendVerificationEmail(user);
        iUserRepository.save(user);
    }

    @Override
    public void resetPassword(String email, String verificationCode, String newPassword) {
        User user = getUserByEmailOrThrow(email);
        validateVerificationCode(user, verificationCode);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setVerificationCode(null);
        user.setVerificationCodeExpiresAt(null);
        iUserRepository.save(user);
    }

    @Override
    public String handleOAuthLogin(OAuth2AuthenticationToken authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalArgumentException("Authentication token or principal is null");
        }

        OAuth2User oAuth2User = authentication.getPrincipal();
        String provider = authentication.getAuthorizedClientRegistrationId();
        String email = oAuth2User.getAttribute("email");
        String name = getOAuthProviderName(oAuth2User, provider);

        User user = iUserRepository.findByEmail(email).orElseGet(() -> createOAuthUser(name, email));
        CustomUserDetails userDetails = new CustomUserDetails(user);
        return jwtService.generateToken(userDetails);
    }  

    private void validateLoginCredentials(LoginUserDto loginUserDto) {
        if (loginUserDto == null || loginUserDto.getIdentifier() == null || loginUserDto.getPassword() == null) {
            throw new AuthException.UserNotFoundException("Tên người dùng và mật khẩu không được để trống");
        }
    }

    private Authentication authenticateUser(LoginUserDto loginUserDto) {
        try {
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginUserDto.getIdentifier(), loginUserDto.getPassword())
            );
        } catch (Exception e) {
            throw new AuthException.UserNotFoundException("Tên người dùng hoặc mật khẩu không hợp lệ");
        }
    }

    private void verifyAccountStatus(CustomUserDetails customUserDetails) {
        if (!customUserDetails.getUser().isEnabled()) {
            throw new AuthException.AccountNotVerifiedException("Tài khoản chưa được xác minh. Vui lòng xác minh tài khoản của bạn.");
        }
    }

    private void checkIfUserExists(RegisterUserDto registerUserDto) {
        if (iUserRepository.findByEmail(registerUserDto.getEmail()).isPresent()) {
            throw new AuthException.UserAlreadyExistsException("Email đã được đăng ký");
        }

        if (iUserRepository.findByUsername(registerUserDto.getUsername()).isPresent()) {
            throw new AuthException.UsernameAlreadyExistsException("Tên người dùng đã được sử dụng");
        }
    }

    private User createNewUser(RegisterUserDto registerUserDto) {
        User newUser = new User();
        newUser.setEmail(registerUserDto.getEmail());
        newUser.setUsername(registerUserDto.getUsername());
        newUser.setPassword(passwordEncoder.encode(registerUserDto.getPassword()));
        newUser.setEnabled(false);

        Role role = iRoleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new RuntimeException("Không tìm thấy vai trò người dùng"));

        UserRole userRole = new UserRole();
        userRole.setRole(role);
        userRole.setUser(newUser);
        userRole.setStatus(true);

        newUser.getUserRoles().add(userRole);
        return newUser;
    }

    private void sendVerificationEmail(User user) {
        String subject = "Xác minh địa chỉ email của bạn";

        String htmlMessage =
            "<!DOCTYPE html>\n" +
            "<html lang=\"vi\">\n" +
            "<head>\n" +
            "    <meta charset=\"UTF-8\">\n" +
            "    <style>\n" +
            "        body {\n" +
            "            font-family: Arial, sans-serif;\n" +
            "            background-color: #f4f4f4;\n" +
            "            margin: 0;\n" +
            "            padding: 0;\n" +
            "        }\n" +
            "        .container {\n" +
            "            max-width: 600px;\n" +
            "            margin: 20px auto;\n" +
            "            background: #ffffff;\n" +
            "            border-radius: 8px;\n" +
            "            box-shadow: 0 4px 6px rgba(0,0,0,0.1);\n" +
            "            overflow: hidden;\n" +
            "        }\n" +
            "        .header {\n" +
            "            background-color: #4CAF50;\n" +
            "            color: #ffffff;\n" +
            "            padding: 20px;\n" +
            "            text-align: center;\n" +
            "        }\n" +
            "        .content {\n" +
            "            padding: 20px;\n" +
            "            color: #333333;\n" +
            "            line-height: 1.6;\n" +
            "        }\n" +
            "        .code-box {\n" +
            "            font-size: 22px;\n" +
            "            font-weight: bold;\n" +
            "            background: #f0f0f0;\n" +
            "            border: 1px dashed #4CAF50;\n" +
            "            padding: 15px;\n" +
            "            text-align: center;\n" +
            "            margin: 20px 0;\n" +
            "            letter-spacing: 2px;\n" +
            "            border-radius: 6px;\n" +
            "        }\n" +
            "        .footer {\n" +
            "            font-size: 12px;\n" +
            "            color: #777777;\n" +
            "            text-align: center;\n" +
            "            padding: 15px;\n" +
            "            background: #f9f9f9;\n" +
            "        }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"container\">\n" +
            "        <div class=\"header\">\n" +
            "            <h2>Fresh Mart</h2>\n" +
            "        </div>\n" +
            "        <div class=\"content\">\n" +
            "            <p>Xin chào <strong>" + user.getUsername() + "</strong>,</p>\n" +
            "            <p>Cảm ơn bạn đã đăng ký tài khoản. Để hoàn tất quá trình, vui lòng sử dụng mã xác minh dưới đây:</p>\n" +
            "            <div class=\"code-box\">" + user.getVerificationCode() + "</div>\n" +
            "            <p>Mã này chỉ có hiệu lực trong <b>10 phút</b>. Vui lòng không chia sẻ mã cho bất kỳ ai.</p>\n" +
            "            <p>Nếu bạn không đăng ký tài khoản, vui lòng bỏ qua email này.</p>\n" +
            "        </div>\n" +
            "        <div class=\"footer\">\n" +
            "            <p>&copy; 2025 FreshMart. Mọi quyền được bảo lưu.</p>\n" +
            "        </div>\n" +
            "    </div>\n" +
            "</body>\n" +
            "</html>\n";

        try {
            emailService.sendVerificationEmail(user.getEmail(), subject, htmlMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Có lỗi khi gửi email xác minh.");
        }
    }

    private String generateVerificationCode() {
        Random random = new Random();
        return String.valueOf(random.nextInt(900000) + 100000);
    }

    private User getUserByEmailOrThrow(String email) {
        return iUserRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng"));
    }

    private void validateVerificationCode(User user, String verificationCode) {
        if (user.getVerificationCodeExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Mã xác minh đã hết hạn.");
        }
        if (!user.getVerificationCode().equals(verificationCode)) {
            throw new RuntimeException("Mã xác minh không hợp lệ");
        }
    }

    private void enableUserAccount(User user) {
        user.setEnabled(true);
        user.setVerificationCode(null);
        user.setVerificationCodeExpiresAt(null);
        iUserRepository.save(user);
    }

    private String getOAuthProviderName(OAuth2User oAuth2User, String provider) {
        String fullName;
        if ("google".equals(provider)) {
            fullName = oAuth2User.getAttribute("name");
        } else if ("github".equals(provider)) {
            fullName = oAuth2User.getAttribute("login");
        } else {
            throw new IllegalArgumentException("Unsupported provider: " + provider);
        }

        if (fullName != null && fullName.contains(" ")) {
            return fullName.split(" ")[0];
        }
        return fullName;
    }


    private User createOAuthUser(String name, String email) {
        User newUser = new User();
        newUser.setEmail(email);
        newUser.setUsername(name);
        newUser.setPassword(null);
        newUser.setEnabled(true);

        Role role = iRoleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new RuntimeException("Không tìm thấy vai trò người dùng"));

        UserRole userRole = new UserRole();
        userRole.setRole(role);
        userRole.setUser(newUser);
        userRole.setStatus(true);

        newUser.getUserRoles().add(userRole);
        return iUserRepository.save(newUser);
    }
}
