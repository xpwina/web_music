package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;

/**
 * 前台用户修改歌单请求，字段为空表示不修改。
 */
@Data
public class UpdateSongListRequest {

    @Size(max = 100, message = "歌单名称不能超过100个字符")
    private String name;

    @Size(max = 255, message = "封面地址不能超过255个字符")
    private String photo;

    /**
     * 0 公开 1 私密
     */
    @Min(value = 0, message = "公开状态不合法")
    @Max(value = 1, message = "公开状态不合法")
    private Integer isPrivate;
}
