package com.music.player.service;

import com.music.player.dto.ChangePasswordRequest;
import com.music.player.dto.LoginRequest;
import com.music.player.dto.TokenResponse;
import com.music.player.dto.UserInfo;
import com.music.player.entity.AdminUser;
import com.music.player.exception.BusinessException;
import com.music.player.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private static final String ADMIN_ROLE = "ADMIN";
    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private final AdminUserService adminUserService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public TokenResponse login(LoginRequest request) {
        AdminUser admin = adminUserService.getByUsername(request.getUsername());
        if (admin == null || !passwordEncoder.matches(request.getPassword(), admin.getPassword())) {
            throw new BadCredentialsException("用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(admin.getStatus())) {
            throw new DisabledException("账号已被禁用");
        }

        UserDetails userDetails = User.withUsername(admin.getUsername())
                .password(admin.getPassword())
                .authorities(ADMIN_AUTHORITY)
                .build();
        String token = jwtTokenProvider.generateToken(userDetails);
        return new TokenResponse(token, "Bearer", jwtTokenProvider.getExpiresInSeconds(),
                admin.getId(), admin.getUsername(), admin.getUsername(), ADMIN_ROLE);
    }

    public UserInfo currentUser(String username) {
        AdminUser admin = adminUserService.getByUsername(username);
        if (admin == null) {
            throw new BusinessException(404, "管理员不存在");
        }
        return new UserInfo(admin.getId(), admin.getUsername(), admin.getUsername(), ADMIN_ROLE);
    }

    public void changePassword(String username, ChangePasswordRequest request) {
        AdminUser admin = adminUserService.getByUsername(username);
        if (admin == null) {
            throw new BusinessException(404, "管理员不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), admin.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }
        admin.setPassword(passwordEncoder.encode(request.getNewPassword()));
        adminUserService.updateById(admin);
    }
}
