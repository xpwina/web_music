package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.FeedbackRequest;
import com.music.player.entity.AppUser;
import com.music.player.entity.UserFeedback;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.UserFeedbackMapper;
import com.music.player.service.AppUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 用户反馈接口。
 */
@RestController
@RequestMapping("/api/user/feedback")
public class FrontFeedbackController {

    private final AppUserService appUserService;
    private final UserFeedbackMapper userFeedbackMapper;

    public FrontFeedbackController(AppUserService appUserService,
                                   UserFeedbackMapper userFeedbackMapper) {
        this.appUserService = appUserService;
        this.userFeedbackMapper = userFeedbackMapper;
    }

    @PostMapping
    public Result<Void> submit(@Valid @RequestBody FeedbackRequest request, Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        UserFeedback feedback = new UserFeedback();
        feedback.setUserId(user.getId());
        feedback.setContent(request.getContent().trim());
        feedback.setContact(request.getContact() == null ? null : request.getContact().trim());
        feedback.setStatus(0);
        userFeedbackMapper.insert(feedback);
        return Result.ok();
    }
}
