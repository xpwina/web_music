package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.FrontSongListResponse;
import com.music.player.dto.FrontUserDetailResponse;
import com.music.player.dto.PageResponse;
import com.music.player.entity.AppUser;
import com.music.player.entity.SongList;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongListCollectMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.FrontSongListViewService;
import com.music.player.service.FrontUserDetailService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台用户主页接口，公开访问。
 */
@RestController
@RequestMapping("/api/users")
public class FrontUserController {

    private final AppUserService appUserService;
    private final SongListMapper songListMapper;
    private final SongListCollectMapper songListCollectMapper;
    private final FrontSongListViewService viewService;
    private final FrontUserDetailService detailService;

    public FrontUserController(AppUserService appUserService,
                               SongListMapper songListMapper,
                               SongListCollectMapper songListCollectMapper,
                               FrontSongListViewService viewService,
                               FrontUserDetailService detailService) {
        this.appUserService = appUserService;
        this.songListMapper = songListMapper;
        this.songListCollectMapper = songListCollectMapper;
        this.viewService = viewService;
        this.detailService = detailService;
    }

    @GetMapping("/{id}")
    public Result<FrontUserDetailResponse> detail(@PathVariable Long id, Authentication authentication) {
        AppUser user = requireUser(id);
        return Result.ok(detailService.build(user, currentUser(authentication)));
    }

    /**
     * 用户创建的公开发歌单。
     */
    @GetMapping("/{id}/song-lists")
    public Result<PageResponse<FrontSongListResponse>> songLists(@PathVariable Long id,
                                                                @RequestParam(defaultValue = "1") long page,
                                                                @RequestParam(defaultValue = "10") int size) {
        requireUser(id);
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<SongList> songListPage = songListMapper.selectPage(new Page<SongList>(safePage, safeSize),
                new QueryWrapper<SongList>()
                        .eq("user_id", id)
                        .eq("status", 1)
                        .eq("is_private", 0)
                        .orderByDesc("create_time")
                        .orderByDesc("id"));
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    /**
     * 用户收藏的公开歌单。
     */
    @GetMapping("/{id}/collected-song-lists")
    public Result<PageResponse<FrontSongListResponse>> collectedSongLists(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size) {
        requireUser(id);
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<SongList> songListPage = songListCollectMapper.selectCollectedSongLists(
                new Page<SongList>(safePage, safeSize), id);
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    private AppUser requireUser(Long id) {
        AppUser user = appUserService.getById(id);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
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
