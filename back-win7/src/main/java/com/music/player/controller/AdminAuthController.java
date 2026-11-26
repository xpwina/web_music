package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.ChangePasswordRequest;
import com.music.player.dto.LoginRequest;
import com.music.player.dto.TokenResponse;
import com.music.player.dto.UserInfo;
import com.music.player.service.AdminAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public Result<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(adminAuthService.login(request));
    }

    @GetMapping("/me")
    public Result<UserInfo> me(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(adminAuthService.currentUser(userDetails.getUsername()));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        adminAuthService.changePassword(userDetails.getUsername(), request);
        return Result.ok();
    }
}
