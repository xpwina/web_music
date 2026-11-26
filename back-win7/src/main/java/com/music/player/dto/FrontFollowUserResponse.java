package com.music.player.dto;

import lombok.Data;

/**
 * 关注/粉丝列表中的用户信息。
 */
@Data
public class FrontFollowUserResponse {

    private Long id;

    private String nickname;

    private String avatar;

    /**
     * 0 保密 1 男 2 女
     */
    private Integer sex;

    private String signature;

    /**
     * 当前登录用户是否已关注该用户
     */
    private Boolean isFollowing;
}
