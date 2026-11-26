package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 前台用户创建歌单请求。
 */
@Data
public class CreateSongListRequest {

    @NotBlank(message = "歌单名称不能为空")
    @Size(max = 100, message = "歌单名称不能超过100个字符")
    private String name;

    @Size(max = 255, message = "封面地址不能超过255个字符")
    private String photo;

    /**
     * 可选：创建时一并加入歌单的歌曲 id
     */
    @Size(max = 500, message = "一次最多添加 500 首歌曲")
    private List<@NotNull(message = "歌曲ID不能为空") Long> songIds;
}
