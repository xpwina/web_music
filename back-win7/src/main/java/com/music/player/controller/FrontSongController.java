package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.FrontSongResponse;
import com.music.player.dto.PageResponse;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import com.music.player.service.FrontSongViewService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 前台歌曲榜单接口。
 */
@RestController
@RequestMapping("/api/songs")
public class FrontSongController {

    private final SongMapper songMapper;
    private final FrontSongViewService viewService;

    public FrontSongController(SongMapper songMapper,
                               FrontSongViewService viewService) {
        this.songMapper = songMapper;
        this.viewService = viewService;
    }

    @GetMapping("/new")
    public Result<List<FrontSongResponse>> newSongs(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(viewService.toResponses(songMapper.selectPage(page(limit), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("create_time")
                .orderByDesc("id")).getRecords()));
    }

    @GetMapping("/most-played")
    public Result<List<FrontSongResponse>> mostPlayed(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(viewService.toResponses(songMapper.selectPage(page(limit), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("play_count")
                .orderByDesc("id")).getRecords()));
    }

    @GetMapping("/most-collected")
    public Result<List<FrontSongResponse>> mostCollected(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(viewService.toResponses(songMapper.selectPage(page(limit), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("collect_count")
                .orderByDesc("id")).getRecords()));
    }

    @GetMapping("/new/page")
    public Result<PageResponse<FrontSongResponse>> newSongsPage(@RequestParam(defaultValue = "1") long page,
                                                                @RequestParam(defaultValue = "10") int size) {
        return Result.ok(toPageResponse(songMapper.selectPage(pageRequest(page, size), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("create_time")
                .orderByDesc("id"))));
    }

    @GetMapping("/most-played/page")
    public Result<PageResponse<FrontSongResponse>> mostPlayedPage(@RequestParam(defaultValue = "1") long page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(toPageResponse(songMapper.selectPage(pageRequest(page, size), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("play_count")
                .orderByDesc("id"))));
    }

    @GetMapping("/most-collected/page")
    public Result<PageResponse<FrontSongResponse>> mostCollectedPage(@RequestParam(defaultValue = "1") long page,
                                                                     @RequestParam(defaultValue = "10") int size) {
        return Result.ok(toPageResponse(songMapper.selectPage(pageRequest(page, size), new QueryWrapper<Song>()
                .eq("status", 1)
                .orderByDesc("collect_count")
                .orderByDesc("id"))));
    }

    /**
     * 搜索歌曲或歌手，返回不重复的歌曲列表
     */
    @GetMapping("/search")
    public Result<PageResponse<FrontSongResponse>> search(@RequestParam(defaultValue = "") String keyword,
                                                          @RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "10") int size) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String text = keyword == null ? "" : keyword.trim();
        if (!StringUtils.hasText(text)) {
            return Result.ok(PageResponse.of(safePage, safeSize, 0, Collections.emptyList()));
        }
        Page<Song> songPage = songMapper.selectPage(new Page<Song>(safePage, safeSize), new QueryWrapper<Song>()
                .eq("status", 1)
                .and(wrapper -> wrapper.like("name", text).or().like("author", text))
                .orderByDesc("play_count")
                .orderByDesc("id"));
        return Result.ok(toPageResponse(songPage));
    }

    @GetMapping("/{id}")
    public Result<FrontSongResponse> detail(@PathVariable Long id) {
        Song song = songMapper.selectById(id);
        if (song == null || !Integer.valueOf(1).equals(song.getStatus())) {
            throw new BusinessException(404, "歌曲不存在");
        }
        return Result.ok(viewService.toDetail(song));
    }

    @GetMapping("/type/{typeId}")
    public Result<PageResponse<FrontSongResponse>> byType(@PathVariable Long typeId,
                                                          @RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "10") int size) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Song> songPage = songMapper.selectPage(new Page<Song>(safePage, safeSize), new QueryWrapper<Song>()
                .eq("status", 1)
                .eq("type_id", typeId)
                .orderByDesc("create_time")
                .orderByDesc("id"));
        return Result.ok(PageResponse.of(songPage.getCurrent(), songPage.getSize(), songPage.getTotal(),
                viewService.toResponses(songPage.getRecords())));
    }

    private Page<Song> page(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return new Page<Song>(1, safeLimit);
    }

    private Page<Song> pageRequest(long page, int size) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return new Page<Song>(safePage, safeSize);
    }

    private PageResponse<FrontSongResponse> toPageResponse(Page<Song> page) {
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(),
                viewService.toResponses(page.getRecords()));
    }
}
