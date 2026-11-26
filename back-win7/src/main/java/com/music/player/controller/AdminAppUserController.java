package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.AdminUpdateAppUserRequest;
import com.music.player.dto.AppUserOption;
import com.music.player.dto.ResetUserPasswordRequest;
import com.music.player.entity.AppUser;
import com.music.player.exception.BusinessException;
import com.music.player.service.AppUserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 后台用户管理。
 */
@RestController
@RequestMapping("/api/admin/app-users")
public class AdminAppUserController {

    private final AppUserService appUserService;
    private final PasswordEncoder passwordEncoder;

    public AdminAppUserController(AppUserService appUserService, PasswordEncoder passwordEncoder) {
        this.appUserService = appUserService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/options")
    public Result<List<AppUserOption>> options() {
        List<AppUser> users = appUserService.list(new LambdaQueryWrapper<AppUser>()
                .orderByAsc(AppUser::getId));
        return Result.ok(users.stream()
                .map(user -> new AppUserOption(user.getId(), user.getUsername(), user.getNickname()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/page")
    public Result<Page<AppUser>> page(@RequestParam(defaultValue = "1") long current,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Integer status) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        Page<AppUser> page = new Page<AppUser>(safeCurrent, safeSize);

        QueryWrapper<AppUser> wrapper = new QueryWrapper<AppUser>();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like("username", value).or().like("nickname", value));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("id");
        return Result.ok(appUserService.page(page, wrapper));
    }

    @PutMapping("/{id}")
    public Result<AppUser> update(@PathVariable Long id,
                                  @Valid @RequestBody AdminUpdateAppUserRequest request) {
        AppUser user = appUserService.getById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        String nickname = request.getNickname().trim();
        AppUser sameNickname = appUserService.getByNickname(nickname);
        if (sameNickname != null && !sameNickname.getId().equals(id)) {
            throw new BusinessException(409, "昵称已存在");
        }

        Integer sex = request.getSex() == null ? 0 : request.getSex();
        if (sex < 0 || sex > 2) {
            throw new BusinessException(400, "性别取值不正确");
        }
        Integer status = request.getStatus() == null ? user.getStatus() : request.getStatus();
        if (!Integer.valueOf(0).equals(status) && !Integer.valueOf(1).equals(status)) {
            throw new BusinessException(400, "状态取值不正确");
        }

        try {
            appUserService.update(new LambdaUpdateWrapper<AppUser>()
                    .eq(AppUser::getId, id)
                    .set(AppUser::getNickname, nickname)
                    .set(AppUser::getSex, sex)
                    .set(AppUser::getSignature,
                            StringUtils.hasText(request.getSignature()) ? request.getSignature().trim() : null)
                    .set(AppUser::getStatus, status));
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(409, "昵称已存在");
        }
        return Result.ok(appUserService.getById(id));
    }

    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @Valid @RequestBody ResetUserPasswordRequest request) {
        AppUser user = appUserService.getById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        appUserService.update(new LambdaUpdateWrapper<AppUser>()
                .eq(AppUser::getId, id)
                .set(AppUser::getPassword, passwordEncoder.encode(request.getNewPassword())));
        return Result.ok();
    }
}
