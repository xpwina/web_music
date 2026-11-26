package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("song_list_collect")
public class SongListCollect extends BaseEntity {

    private Long userId;

    private Long songListId;
}
