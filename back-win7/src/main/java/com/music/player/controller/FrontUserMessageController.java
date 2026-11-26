package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.PageResponse;
import com.music.player.entity.AppUser;
import com.music.player.entity.UserMessage;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.UserMessageMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.UserMessageService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户的消息接口。
 */
@RestController
@RequestMapping("/api/user/messages")
public class FrontUserMessageController {

    private final AppUserService appUserService;
    private final UserMessageMapper userMessageMapper;
    private final UserMessageService userMessageService;

    public FrontUserMessageController(AppUserService appUserService,
                                      UserMessageMapper userMessageMapper,
                                      UserMessageService userMessageService) {
        this.appUserService = appUserService;
        this.userMessageMapper = userMessageMapper;
        this.userMessageService = userMessageService;
    }

    /**
     * 我的消息列表（分页）。
     */
    @GetMapping
    public Result<PageResponse<UserMessage>> list(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  Authentication authentication) {
        AppUser user = currentUser(authentication);
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<UserMessage> messagePage = userMessageMapper.selectPage(
                new Page<UserMessage>(safePage, safeSize),
                new QueryWrapper<UserMessage>()
                        .eq("user_id", user.getId())
                        .orderByDesc("id"));
        return Result.ok(PageResponse.of(messagePage.getCurrent(), messagePage.getSize(),
                messagePage.getTotal(), messagePage.getRecords()));
    }

    /**
     * 未读消息数量。
     */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount(Authentication authentication) {
        AppUser user = currentUser(authentication);
        return Result.ok(userMessageService.unreadCount(user.getId()));
    }

    /**
     * 标记单条消息为已读。
     */
    @Transactional
    @PostMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id, Authentication authentication) {
        AppUser user = currentUser(authentication);
        userMessageMapper.update(null, new LambdaUpdateWrapper<UserMessage>()
                .eq(UserMessage::getId, id)
                .eq(UserMessage::getUserId, user.getId())
                .set(UserMessage::getIsRead, 1));
        return Result.ok();
    }

    /**
     * 全部标记为已读。
     */
    @Transactional
    @PostMapping("/read-all")
    public Result<Void> markAllRead(Authentication authentication) {
        AppUser user = currentUser(authentication);
        userMessageMapper.update(null, new LambdaUpdateWrapper<UserMessage>()
                .eq(UserMessage::getUserId, user.getId())
                .eq(UserMessage::getIsRead, 0)
                .set(UserMessage::getIsRead, 1));
        return Result.ok();
    }

    private AppUser currentUser(Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
}
