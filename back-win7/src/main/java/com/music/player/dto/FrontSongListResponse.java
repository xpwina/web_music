package com.music.player.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FrontSongListResponse {

    private Long id;

    private String name;

    private Long userId;

    private Integer collectCount;

    private Long totalPlayCount;

    /**
     * 歌单内未下架歌曲数量
     */
    private Integer songCount;

    private String photo;

    private Integer isPrefer;

    private Integer isHot;

    private Integer isOfficial;

    private Integer isPrivate;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    private FrontUserSummary user;

    /**
     * 当前登录用户是否已收藏，仅歌单歌曲列表接口返回。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean isCollected;
}
