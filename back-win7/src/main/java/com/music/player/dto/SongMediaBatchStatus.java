package com.music.player.dto;

import lombok.Data;

/**
 * 批量获取歌曲媒体资源（歌词/封面）的任务状态。
 */
@Data
public class SongMediaBatchStatus {

    private boolean running;

    private int total;

    private int processed;

    private int success;

    private int failed;
}
