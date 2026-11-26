package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.dto.FrontSongListResponse;
import com.music.player.dto.FrontSongResponse;
import com.music.player.dto.RandomPageResponse;
import com.music.player.entity.Song;
import com.music.player.entity.SongList;
import com.music.player.mapper.SongListMapper;
import com.music.player.mapper.SongMapper;
import com.music.player.service.FrontSongListViewService;
import com.music.player.service.FrontSongViewService;
import com.music.player.service.RandomOrderCache;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 前台随机歌曲 / 随机歌单接口。
 *
 * <p>seed 决定随机顺序：首次请求不传 seed 时由服务端生成并返回，
 * 后续翻页携带同一个 seed 即可保证跨页不重复；传入新的 seed 即开始一条新的随机序列。</p>
 */
@RestController
@RequestMapping("/api")
public class RandomMediaController {

    private static final int MAX_PAGE_SIZE = 50;

    private final SongMapper songMapper;
    private final SongListMapper songListMapper;
    private final FrontSongViewService songViewService;
    private final FrontSongListViewService songListViewService;
    private final RandomOrderCache randomOrderCache;

    public RandomMediaController(SongMapper songMapper,
                                 SongListMapper songListMapper,
                                 FrontSongViewService songViewService,
                                 FrontSongListViewService songListViewService,
                                 RandomOrderCache randomOrderCache) {
        this.songMapper = songMapper;
        this.songListMapper = songListMapper;
        this.songViewService = songViewService;
        this.songListViewService = songListViewService;
        this.randomOrderCache = randomOrderCache;
    }

    /**
     * 随机歌曲列表，同一 seed 下跨页不重复。
     */
    @GetMapping("/songs/random")
    public Result<RandomPageResponse<FrontSongResponse>> randomSongs(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long seed) {
        long safePage = Math.max(page, 1L);
        int safeSize = normalizeSize(size);
        long actualSeed = normalizeSeed(seed);

        List<Long> order = randomOrderCache.order("songs", actualSeed, () -> songMapper
                .selectList(new QueryWrapper<Song>().select("id").eq("status", 1).orderByAsc("id"))
                .stream()
                .map(Song::getId)
                .collect(Collectors.toList()));

        List<Long> pageIds = slice(order, safePage, safeSize);
        List<FrontSongResponse> records = Collections.emptyList();
        if (!pageIds.isEmpty()) {
            Map<Long, Song> songMap = songMapper.selectBatchIds(pageIds).stream()
                    .collect(Collectors.toMap(Song::getId, Function.identity()));
            List<Song> songs = pageIds.stream()
                    .map(songMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            records = songViewService.toResponses(songs);
        }
        return Result.ok(RandomPageResponse.of(actualSeed, safePage, safeSize, order.size(), records));
    }

    /**
     * 随机歌单列表，同一 seed 下跨页不重复，返回歌单所属用户详情。
     */
    @GetMapping("/song-lists/random")
    public Result<RandomPageResponse<FrontSongListResponse>> randomSongLists(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long seed) {
        long safePage = Math.max(page, 1L);
        int safeSize = normalizeSize(size);
        long actualSeed = normalizeSeed(seed);

        List<Long> order = randomOrderCache.order("song-lists", actualSeed, () -> songListMapper
                .selectList(new QueryWrapper<SongList>().select("id")
                        .eq("status", 1)
                        .eq("is_private", 0)
                        .orderByAsc("id"))
                .stream()
                .map(SongList::getId)
                .collect(Collectors.toList()));

        List<Long> pageIds = slice(order, safePage, safeSize);
        List<FrontSongListResponse> records = Collections.emptyList();
        if (!pageIds.isEmpty()) {
            Map<Long, SongList> songListMap = songListMapper.selectBatchIds(pageIds).stream()
                    .collect(Collectors.toMap(SongList::getId, Function.identity()));
            List<SongList> songLists = pageIds.stream()
                    .map(songListMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            records = songListViewService.toResponses(songLists);
        }
        return Result.ok(RandomPageResponse.of(actualSeed, safePage, safeSize, order.size(), records));
    }

    private int normalizeSize(int size) {
        return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    }

    private long normalizeSeed(Long seed) {
        if (seed != null) {
            return seed;
        }
        return ThreadLocalRandom.current().nextLong(1L, Long.MAX_VALUE);
    }

    private List<Long> slice(List<Long> order, long page, int size) {
        long total = order.size();
        long pages = (total + size - 1) / size;
        if (page > pages) {
            return Collections.emptyList();
        }
        int start = (int) ((page - 1) * size);
        int end = Math.min(start + size, order.size());
        return order.subList(start, end);
    }
}
