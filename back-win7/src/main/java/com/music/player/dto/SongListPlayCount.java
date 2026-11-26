package com.music.player.dto;

import lombok.Data;

/**
 * 歌单歌曲总播放量统计。
 */
@Data
public class SongListPlayCount {

    private Long songListId;

    private Long totalPlayCount;
}
