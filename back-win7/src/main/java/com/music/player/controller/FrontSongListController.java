package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.FrontSongListResponse;
import com.music.player.dto.FrontSongListSongsResponse;
import com.music.player.dto.FrontSongResponse;
import com.music.player.dto.PageResponse;
import com.music.player.entity.AppUser;
import com.music.player.entity.Song;
import com.music.player.entity.SongList;
import com.music.player.mapper.PlayListSongMapper;
import com.music.player.mapper.SongListCollectMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.FrontSongListViewService;
import com.music.player.service.FrontSongViewService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 前台歌单榜单接口。
 */
@RestController
@RequestMapping("/api/song-lists")
public class FrontSongListController {

    private final SongListMapper songListMapper;
    private final SongListCollectMapper songListCollectMapper;
    private final PlayListSongMapper playListSongMapper;
    private final FrontSongListViewService viewService;
    private final FrontSongViewService songViewService;
    private final AppUserService appUserService;

    public FrontSongListController(SongListMapper songListMapper,
                                   SongListCollectMapper songListCollectMapper,
                                   PlayListSongMapper playListSongMapper,
                                   FrontSongListViewService viewService,
                                   FrontSongViewService songViewService,
                                   AppUserService appUserService) {
        this.songListMapper = songListMapper;
        this.songListCollectMapper = songListCollectMapper;
        this.playListSongMapper = playListSongMapper;
        this.viewService = viewService;
        this.songViewService = songViewService;
        this.appUserService = appUserService;
    }

    @GetMapping("/hot")
    public Result<List<FrontSongListResponse>> hot(@RequestParam(defaultValue = "10") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        Page<SongList> page = new Page<SongList>(1, safeLimit);
        QueryWrapper<SongList> wrapper = new QueryWrapper<SongList>()
                .eq("status", 1)
                .eq("is_hot", 1)
                .eq("is_private", 0)
                .orderByDesc("collect_count")
                .orderByDesc("total_play_count")
                .orderByDesc("id");
        List<SongList> songLists = songListMapper.selectPage(page, wrapper).getRecords();
        return Result.ok(viewService.toResponses(songLists));
    }

    @GetMapping("/hot/page")
    public Result<PageResponse<FrontSongListResponse>> hotPage(@RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "10") int size) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        QueryWrapper<SongList> wrapper = new QueryWrapper<SongList>()
                .eq("status", 1)
                .eq("is_hot", 1)
                .eq("is_private", 0)
                .orderByDesc("collect_count")
                .orderByDesc("total_play_count")
                .orderByDesc("id");
        Page<SongList> songListPage = songListMapper.selectPage(new Page<SongList>(safePage, safeSize), wrapper);
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    @GetMapping("/prefer")
    public Result<List<FrontSongListResponse>> prefer(@RequestParam(defaultValue = "10") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        Page<SongList> page = new Page<SongList>(1, safeLimit);
        QueryWrapper<SongList> wrapper = new QueryWrapper<SongList>()
                .eq("status", 1)
                .eq("is_prefer", 1)
                .eq("is_private", 0)
                .orderByDesc("collect_count")
                .orderByDesc("total_play_count")
                .orderByDesc("id");
        List<SongList> songLists = songListMapper.selectPage(page, wrapper).getRecords();
        return Result.ok(viewService.toResponses(songLists));
    }

    @GetMapping("/prefer/page")
    public Result<PageResponse<FrontSongListResponse>> preferPage(@RequestParam(defaultValue = "1") long page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        QueryWrapper<SongList> wrapper = new QueryWrapper<SongList>()
                .eq("status", 1)
                .eq("is_prefer", 1)
                .eq("is_private", 0)
                .orderByDesc("collect_count")
                .orderByDesc("total_play_count")
                .orderByDesc("id");
        Page<SongList> songListPage = songListMapper.selectPage(new Page<SongList>(safePage, safeSize), wrapper);
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    @GetMapping("/{id}/songs")
    public Result<FrontSongListSongsResponse> songs(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    Authentication authentication) {
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        SongList songList = songListMapper.selectById(id);
        AppUser user = currentUser(authentication);
        boolean owner = user != null && songList != null && user.getId().equals(songList.getUserId());
        if (songList == null
                || !Integer.valueOf(1).equals(songList.getStatus())
                || (Integer.valueOf(1).equals(songList.getIsPrivate()) && !owner)) {
            return Result.ok(FrontSongListSongsResponse.of(safePage, safeSize, 0,
                    Collections.emptyList(), null));
        }
        Page<Song> songPage = playListSongMapper.selectSongsBySongListId(new Page<Song>(safePage, safeSize), id);
        FrontSongListResponse songListResponse =
                viewService.toResponses(Collections.singletonList(songList)).get(0);
        songListResponse.setIsCollected(isCollected(id, authentication));
        return Result.ok(FrontSongListSongsResponse.of(songPage.getCurrent(), safeSize, songPage.getTotal(),
                songViewService.toResponses(songPage.getRecords()), songListResponse));
    }

    private boolean isCollected(Long songListId, Authentication authentication) {
        AppUser user = currentUser(authentication);
        return user != null && songListCollectMapper.countByUserAndList(user.getId(), songListId) > 0;
    }

    private AppUser currentUser(Authentication authentication) {
        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return null;
        }
        return appUserService.getByUsername(authentication.getName());
    }
}
