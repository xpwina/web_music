package com.music.player.service;

import com.music.player.dto.LoginRequest;
import com.music.player.dto.RegisterRequest;
import com.music.player.dto.TokenResponse;
import com.music.player.dto.UserInfo;
import com.music.player.entity.AppUser;
import com.music.player.exception.BusinessException;
import com.music.player.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEFAULT_ROLE = "USER";
    private static final String DEFAULT_AUTHORITY = "ROLE_USER";

    private final AppUserService appUserService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (appUserService.getByUsername(username) != null) {
            throw new BusinessException(409, "用户名已存在");
        }

        String nickname = StringUtils.hasText(request.getNickname())
                ? request.getNickname().trim()
                : username;
        if (appUserService.getByNickname(nickname) != null) {
            throw new BusinessException(409, "昵称已存在");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setSex(0);
        user.setStatus(1);

        try {
            appUserService.save(user);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(409, "用户名或昵称已存在");
        }

        return buildTokenResponse(user);
    }

    public TokenResponse login(LoginRequest request) {
        String username = request.getUsername().trim();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, request.getPassword()));
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        AppUser user = appUserService.getByUsername(userDetails.getUsername());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return buildTokenResponse(user);
    }

    public UserInfo currentUser(String username) {
        AppUser user = appUserService.getByUsername(username);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return new UserInfo(user.getId(), user.getUsername(), user.getNickname(), DEFAULT_ROLE);
    }

    private TokenResponse buildTokenResponse(AppUser user) {
        UserDetails userDetails = User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(DEFAULT_AUTHORITY)
                .build();
        String token = jwtTokenProvider.generateToken(userDetails);
        return new TokenResponse(token, "Bearer", jwtTokenProvider.getExpiresInSeconds(),
                user.getId(), user.getUsername(), user.getNickname(), DEFAULT_ROLE);
    }
}
