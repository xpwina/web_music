package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量收藏歌曲请求。
 */
@Data
public class CollectSongsRequest {

    @NotEmpty(message = "歌曲ID列表不能为空")
    private List<Long> songIds;
}
