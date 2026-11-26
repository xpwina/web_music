package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.entity.UserMessage;
import com.music.player.mapper.UserMessageMapper;
import org.springframework.stereotype.Service;

/**
 * 用户站内消息。
 */
@Service
public class UserMessageService {

    public static final int TYPE_FOLLOW = 1;
    public static final int TYPE_UNFOLLOW = 2;
    public static final int TYPE_SONG_LIST_PREFER = 3;
    public static final int TYPE_SONG_LIST_HOT = 4;

    private final UserMessageMapper userMessageMapper;

    public UserMessageService(UserMessageMapper userMessageMapper) {
        this.userMessageMapper = userMessageMapper;
    }

    public void send(Long userId, int type, String title, String content) {
        if (userId == null || userId <= 0) {
            return;
        }
        UserMessage message = new UserMessage();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setIsRead(0);
        userMessageMapper.insert(message);
    }

    public long unreadCount(Long userId) {
        return userMessageMapper.selectCount(new QueryWrapper<UserMessage>()
                .eq("user_id", userId)
                .eq("is_read", 0));
    }
}
