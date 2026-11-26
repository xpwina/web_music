package com.music.player.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Collections;
import java.util.List;

/**
 * 歌单歌曲分页响应，额外携带歌单信息和歌单歌曲总播放量。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FrontSongListSongsResponse extends PageResponse<FrontSongResponse> {

    /**
     * 歌单信息
     */
    private FrontSongListResponse songList;

    private Long songListId;

    private Long totalPlayCount;

    public static FrontSongListSongsResponse of(long page, int size, long total,
                                                List<FrontSongResponse> records,
                                                FrontSongListResponse songList) {
        FrontSongListSongsResponse response = new FrontSongListSongsResponse();
        response.setPage(page);
        response.setSize(size);
        response.setTotal(total);
        response.setPages(size <= 0 ? 0 : (total + size - 1) / size);
        response.setRecords(records == null ? Collections.<FrontSongResponse>emptyList() : records);
        response.setSongList(songList);
        response.setSongListId(songList == null ? null : songList.getId());
        response.setTotalPlayCount(songList == null || songList.getTotalPlayCount() == null
                ? 0L : songList.getTotalPlayCount());
        return response;
    }
}
