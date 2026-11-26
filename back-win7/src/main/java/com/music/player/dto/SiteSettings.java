package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class SiteSettings {

    @NotBlank(message = "网站名称不能为空")
    @Size(max = 100, message = "网站名称不能超过100个字符")
    private String siteName;

    private String siteLogo;

    /**
     * 歌曲缺省封面
     */
    private String defaultSongCover;

    /**
     * 歌单缺省封面
     */
    private String defaultSongListCover;

    /**
     * 用户缺省头像
     */
    private String defaultUserAvatar;

    /**
     * ICP 备案号
     */
    @Size(max = 100, message = "备案号不能超过100个字符")
    private String icpNumber;

    /**
     * ICP 备案链接
     */
    @Size(max = 255, message = "备案链接不能超过255个字符")
    private String icpLink;
}
