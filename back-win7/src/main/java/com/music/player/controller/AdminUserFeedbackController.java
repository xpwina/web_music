package com.music.player.controller;

import com.music.player.entity.UserFeedback;
import com.music.player.mapper.UserFeedbackMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/**
 * 后台用户反馈管理接口。
 */
@RestController
@RequestMapping("/api/admin/feedback")
public class AdminUserFeedbackController extends BaseAdminCrudController<UserFeedback> {

    public AdminUserFeedbackController(UserFeedbackMapper userFeedbackMapper) {
        super(userFeedbackMapper);
    }

    @Override
    protected List<String> searchFields() {
        return Arrays.asList("content", "contact");
    }
}
