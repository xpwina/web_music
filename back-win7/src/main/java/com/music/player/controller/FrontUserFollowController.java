package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.FrontFollowUserResponse;
import com.music.player.dto.PageResponse;
import com.music.player.dto.SiteSettings;
import com.music.player.entity.AppUser;
import com.music.player.entity.UserFollow;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.UserFollowMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.SiteSettingsService;
import com.music.player.service.UserMessageService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前登录用户的关注接口。
 */
@RestController
@RequestMapping("/api/user/follows")
public class FrontUserFollowController {

    private final AppUserService appUserService;
    private final UserFollowMapper userFollowMapper;
    private final SiteSettingsService siteSettingsService;
    private final UserMessageService userMessageService;

    public FrontUserFollowController(AppUserService appUserService,
                                     UserFollowMapper userFollowMapper,
                                     SiteSettingsService siteSettingsService,
                                     UserMessageService userMessageService) {
        this.appUserService = appUserService;
        this.userFollowMapper = userFollowMapper;
        this.siteSettingsService = siteSettingsService;
        this.userMessageService = userMessageService;
    }

    /**
     * 我关注的用户列表（分页）。
     */
    @GetMapping("/users")
    public Result<PageResponse<FrontFollowUserResponse>> followingUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        AppUser user = currentUser(authentication);
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<AppUser> userPage = userFollowMapper.selectFollowingUsers(
                new Page<AppUser>(safePage, safeSize), user.getId());
        return Result.ok(PageResponse.of(userPage.getCurrent(), userPage.getSize(), userPage.getTotal(),
                toResponses(userPage.getRecords(), user.getId())));
    }

    /**
     * 我的粉丝列表（分页）。
     */
    @GetMapping("/followers")
    public Result<PageResponse<FrontFollowUserResponse>> followers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        AppUser user = currentUser(authentication);
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<AppUser> userPage = userFollowMapper.selectFollowerUsers(
                new Page<AppUser>(safePage, safeSize), user.getId());
        return Result.ok(PageResponse.of(userPage.getCurrent(), userPage.getSize(), userPage.getTotal(),
                toResponses(userPage.getRecords(), user.getId())));
    }

    /**
     * 关注用户，重复关注幂等。
     */
    @Transactional
    @PostMapping("/{id}")
    public Result<Void> follow(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = currentUser(authentication);
        if (user.getId().equals(id)) {
            throw new BusinessException(400, "不能关注自己");
        }
        AppUser target = appUserService.getById(id);
        if (target == null || !Integer.valueOf(1).equals(target.getStatus())) {
            throw new BusinessException(404, "用户不存在");
        }
        if (userFollowMapper.countByUserAndTarget(user.getId(), id) > 0) {
            return Result.ok();
        }
        UserFollow follow = new UserFollow();
        follow.setUserId(user.getId());
        follow.setFollowUserId(id);
        try {
            userFollowMapper.insert(follow);
        } catch (DuplicateKeyException e) {
            return Result.ok();
        }
        userMessageService.send(id, UserMessageService.TYPE_FOLLOW, "新的关注",
                user.getNickname() + " 关注了你");
        return Result.ok();
    }

    /**
     * 取消关注，未关注时幂等。
     */
    @Transactional
    @DeleteMapping("/{id}")
    public Result<Void> unfollow(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = currentUser(authentication);
        int deleted = userFollowMapper.delete(new QueryWrapper<UserFollow>()
                .eq("user_id", user.getId())
                .eq("follow_user_id", id));
        if (deleted > 0 && appUserService.getById(id) != null) {
            userMessageService.send(id, UserMessageService.TYPE_UNFOLLOW, "取消关注",
                    user.getNickname() + " 取消了对你的关注");
        }
        return Result.ok();
    }

    private List<FrontFollowUserResponse> toResponses(List<AppUser> users, Long currentUserId) {
        if (users == null || users.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = users.stream().map(AppUser::getId).collect(Collectors.toSet());
        Set<Long> followingIds = userIds.isEmpty()
                ? Collections.<Long>emptySet()
                : userFollowMapper.selectFollowingIds(currentUserId, userIds).stream()
                        .collect(Collectors.toSet());

        SiteSettings settings = siteSettingsService.get();
        String defaultAvatar = settings.getDefaultUserAvatar();
        return users.stream().map(item -> {
            FrontFollowUserResponse response = new FrontFollowUserResponse();
            response.setId(item.getId());
            response.setNickname(item.getNickname());
            response.setAvatar(StringUtils.hasText(item.getAvatar()) ? item.getAvatar() : defaultAvatar);
            response.setSex(item.getSex() == null ? 0 : item.getSex());
            response.setSignature(item.getSignature());
            response.setIsFollowing(followingIds.contains(item.getId()));
            return response;
        }).collect(Collectors.toList());
    }

    private AppUser currentUser(Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
}
