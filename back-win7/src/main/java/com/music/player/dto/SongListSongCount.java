package com.music.player.dto;

import lombok.Data;

/**
 * 歌单歌曲数量统计。
 */
@Data
public class SongListSongCount {

    private Long songListId;

    private Integer songCount;
}
