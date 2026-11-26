package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 歌单与歌曲关联。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("play_list_song")
public class PlayListSong extends BaseEntity {

    private Long songListId;

    private Long songId;

    private Integer sort;
}
