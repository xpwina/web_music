package com.music.player.dto;

import lombok.Data;

/**
 * 前台用户详情。
 */
@Data
public class FrontUserDetailResponse {

    private Long id;

    private String nickname;

    private String avatar;

    /**
     * 0 保密 1 男 2 女
     */
    private Integer sex;

    private String signature;

    private Long followerCount;

    private Long followingCount;

    /**
     * 收藏歌曲数（仅未下架歌曲）
     */
    private Long collectedSongCount;

    /**
     * 创建的公开发歌单数
     */
    private Long songListCount;

    /**
     * 最近播放歌曲数（仅未下架歌曲）
     */
    private Long recentPlayCount;

    /**
     * 收藏的公开发歌单数
     */
    private Long collectedSongListCount;

    /**
     * 当前登录用户是否已关注
     */
    private Boolean isFollowing;

    /**
     * 是否为当前登录用户本人
     */
    private Boolean isSelf;
}
