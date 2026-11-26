package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.CollectSongsRequest;
import com.music.player.dto.FrontSongResponse;
import com.music.player.dto.PageResponse;
import com.music.player.entity.AppUser;
import com.music.player.entity.Song;
import com.music.player.entity.UserMusicCollect;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import com.music.player.mapper.UserMusicCollectMapper;
import com.music.player.mapper.UserMusicPlayMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.FrontSongViewService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前登录用户的前台音乐数据接口。
 */
@RestController
@RequestMapping("/api/user/music")
public class FrontUserMusicController {

    private final AppUserService appUserService;
    private final UserMusicCollectMapper collectMapper;
    private final UserMusicPlayMapper playMapper;
    private final SongMapper songMapper;
    private final FrontSongViewService viewService;

    public FrontUserMusicController(AppUserService appUserService,
                                    UserMusicCollectMapper collectMapper,
                                    UserMusicPlayMapper playMapper,
                                    SongMapper songMapper,
                                    FrontSongViewService viewService) {
        this.appUserService = appUserService;
        this.collectMapper = collectMapper;
        this.playMapper = playMapper;
        this.songMapper = songMapper;
        this.viewService = viewService;
    }

    @GetMapping("/collects")
    public Result<Page<FrontSongResponse>> collectedSongs(@RequestParam(defaultValue = "1") long current,
                                                          @RequestParam(defaultValue = "20") long size,
                                                          Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        Page<Song> page = collectMapper.selectCollectedSongs(
                new Page<Song>(safeCurrent, safeSize), user.getId());
        return Result.ok(viewService.toPage(page));
    }

    @GetMapping("/collects/page")
    public Result<PageResponse<FrontSongResponse>> collectedSongsPage(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        long safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Song> songPage = collectMapper.selectCollectedSongs(
                new Page<Song>(safePage, safeSize), user.getId());
        return Result.ok(PageResponse.of(songPage.getCurrent(), songPage.getSize(), songPage.getTotal(),
                viewService.toResponses(songPage.getRecords())));
    }

    /**
     * 获取当前用户收藏的歌曲数量，与收藏列表口径一致（仅统计未下架歌曲）。
     */
    @GetMapping("/collects/count")
    public Result<Integer> collectedSongsCount(Authentication authentication) {
        AppUser user = currentUser(authentication);
        return Result.ok(collectMapper.countByUser(user.getId()));
    }

    /**
     * 最近播放（分页）。
     */
    @GetMapping("/recent/page")
    public Result<PageResponse<FrontSongResponse>> recentSongsPage(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        AppUser user = currentUser(authentication);
        long safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Song> songPage = playMapper.selectRecentSongs(new Page<Song>(safePage, safeSize), user.getId());
        return Result.ok(PageResponse.of(songPage.getCurrent(), songPage.getSize(), songPage.getTotal(),
                viewService.toResponses(songPage.getRecords())));
    }

    /**
     * 收藏歌曲，重复收藏幂等。
     */
    @Transactional
    @PostMapping("/{id}/collect")
    public Result<Void> collect(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = currentUser(authentication);
        Song song = songMapper.selectById(id);
        if (song == null || !Integer.valueOf(1).equals(song.getStatus())) {
            throw new BusinessException(404, "歌曲不存在");
        }
        if (collectMapper.countByUserAndSong(user.getId(), id) > 0) {
            return Result.ok();
        }
        UserMusicCollect collect = new UserMusicCollect();
        collect.setUserId(user.getId());
        collect.setSongId(id);
        try {
            collectMapper.insert(collect);
        } catch (DuplicateKeyException e) {
            return Result.ok();
        }
        songMapper.incrementCollectCount(id);
        return Result.ok();
    }

    /**
     * 批量收藏歌曲，已收藏的歌曲自动跳过，返回本次新增收藏数量。
     */
    @Transactional
    @PostMapping("/batch/collect")
    public Result<Integer> batchCollect(@Valid @RequestBody CollectSongsRequest request,
                                        Authentication authentication) {
        AppUser user = currentUser(authentication);
        Set<Long> uniqueIds = request.getSongIds().stream()
                .filter(songId -> songId != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (uniqueIds.isEmpty()) {
            return Result.ok(0);
        }
        Set<Long> validIds = songMapper.selectBatchIds(uniqueIds).stream()
                .filter(song -> Integer.valueOf(1).equals(song.getStatus()))
                .map(Song::getId)
                .collect(Collectors.toSet());
        if (validIds.isEmpty()) {
            return Result.ok(0);
        }
        Set<Long> collectedIds = collectMapper.selectList(new QueryWrapper<UserMusicCollect>()
                        .eq("user_id", user.getId())
                        .in("song_id", validIds)).stream()
                .map(UserMusicCollect::getSongId)
                .collect(Collectors.toSet());
        int added = 0;
        for (Long songId : validIds) {
            if (collectedIds.contains(songId)) {
                continue;
            }
            UserMusicCollect collect = new UserMusicCollect();
            collect.setUserId(user.getId());
            collect.setSongId(songId);
            try {
                collectMapper.insert(collect);
            } catch (DuplicateKeyException e) {
                continue;
            }
            songMapper.incrementCollectCount(songId);
            added++;
        }
        return Result.ok(added);
    }

    /**
     * 取消收藏歌曲，未收藏时幂等。
     */
    @Transactional
    @DeleteMapping("/{id}/collect")
    public Result<Void> uncollect(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = currentUser(authentication);
        int deleted = collectMapper.delete(new QueryWrapper<UserMusicCollect>()
                .eq("user_id", user.getId())
                .eq("song_id", id));
        if (deleted > 0) {
            songMapper.decrementCollectCount(id);
        }
        return Result.ok();
    }

    /**
     * 批量取消收藏歌曲，未收藏的歌曲自动跳过，返回本次取消收藏数量。
     */
    @Transactional
    @PostMapping("/batch/uncollect")
    public Result<Integer> batchUncollect(@Valid @RequestBody CollectSongsRequest request,
                                          Authentication authentication) {
        AppUser user = currentUser(authentication);
        Set<Long> uniqueIds = request.getSongIds().stream()
                .filter(songId -> songId != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (uniqueIds.isEmpty()) {
            return Result.ok(0);
        }
        Set<Long> collectedIds = collectMapper.selectList(new QueryWrapper<UserMusicCollect>()
                        .eq("user_id", user.getId())
                        .in("song_id", uniqueIds)).stream()
                .map(UserMusicCollect::getSongId)
                .collect(Collectors.toSet());
        if (collectedIds.isEmpty()) {
            return Result.ok(0);
        }
        int removed = collectMapper.delete(new QueryWrapper<UserMusicCollect>()
                .eq("user_id", user.getId())
                .in("song_id", collectedIds));
        if (removed > 0) {
            for (Long songId : collectedIds) {
                songMapper.decrementCollectCount(songId);
            }
        }
        return Result.ok(collectedIds.size());
    }

    private AppUser currentUser(Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
}
