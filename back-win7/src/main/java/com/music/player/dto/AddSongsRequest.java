package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 歌单追加歌曲请求。
 */
@Data
public class AddSongsRequest {

    @NotEmpty(message = "歌曲ID列表不能为空")
    private List<Long> songIds;
}
