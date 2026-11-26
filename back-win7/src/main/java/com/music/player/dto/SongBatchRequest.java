package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

@Data
public class SongBatchRequest {

    @NotEmpty(message = "请选择歌曲")
    @Size(max = 500, message = "一次最多操作 500 首歌曲")
    private List<@NotNull(message = "歌曲ID不能为空") Long> ids;

    private Long typeId;
}
