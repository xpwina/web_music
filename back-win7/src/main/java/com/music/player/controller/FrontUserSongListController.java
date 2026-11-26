package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.dto.AddSongsRequest;
import com.music.player.dto.CreateSongListRequest;
import com.music.player.dto.FrontSongListResponse;
import com.music.player.dto.PageResponse;
import com.music.player.dto.UpdateSongListRequest;
import com.music.player.entity.AppUser;
import com.music.player.entity.PlayListSong;
import com.music.player.entity.Song;
import com.music.player.entity.SongList;
import com.music.player.entity.SongListCollect;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.PlayListSongMapper;
import com.music.player.mapper.SongListCollectMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.mapper.SongMapper;
import com.music.player.service.AppUserService;
import com.music.player.service.FrontSongListViewService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 当前登录用户的前台歌单接口。
 */
@RestController
@RequestMapping("/api/user/song-lists")
public class FrontUserSongListController {

    private static final Logger log = LoggerFactory.getLogger(FrontUserSongListController.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final AppUserService appUserService;
    private final SongListMapper songListMapper;
    private final SongListCollectMapper songListCollectMapper;
    private final PlayListSongMapper playListSongMapper;
    private final SongMapper songMapper;
    private final FrontSongListViewService viewService;
    private final String storageRoot;
    private final String publicPath;

    public FrontUserSongListController(AppUserService appUserService,
                                       SongListMapper songListMapper,
                                       SongListCollectMapper songListCollectMapper,
                                       PlayListSongMapper playListSongMapper,
                                       SongMapper songMapper,
                                       FrontSongListViewService viewService,
                                       @Value("${music.storage.root:./storage}") String storageRoot,
                                       @Value("${music.storage.public-path:/files}") String publicPath) {
        this.appUserService = appUserService;
        this.songListMapper = songListMapper;
        this.songListCollectMapper = songListCollectMapper;
        this.playListSongMapper = playListSongMapper;
        this.songMapper = songMapper;
        this.viewService = viewService;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    /**
     * 获取当前用户的歌单列表，包含自己创建的私有歌单。
     */
    @GetMapping
    public Result<PageResponse<FrontSongListResponse>> list(@RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "10") int size,
                                                            Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<SongList> songListPage = songListMapper.selectPage(new Page<SongList>(safePage, safeSize),
                new QueryWrapper<SongList>()
                        .eq("user_id", user.getId())
                        .orderByDesc("create_time")
                        .orderByDesc("id"));
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    /**
     * 我收藏的歌单（分页）。
     */
    @GetMapping("/collects")
    public Result<PageResponse<FrontSongListResponse>> collectedSongLists(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        long safePage = Math.max(page, 1L);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<SongList> songListPage = songListCollectMapper.selectCollectedSongLists(
                new Page<SongList>(safePage, safeSize), user.getId());
        return Result.ok(PageResponse.of(songListPage.getCurrent(), songListPage.getSize(),
                songListPage.getTotal(), viewService.toResponses(songListPage.getRecords())));
    }

    /**
     * 新增歌单，用户通过前台创建的歌单固定为私有歌单；可选传 songIds 一并加入歌曲。
     */
    @Transactional
    @PostMapping
    public Result<FrontSongListResponse> create(@Valid @RequestBody CreateSongListRequest request,
                                                Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        SongList songList = new SongList();
        songList.setName(request.getName().trim());
        songList.setPhoto(request.getPhoto());
        songList.setUserId(user.getId());
        songList.setCollectCount(0);
        songList.setTotalPlayCount(0L);
        songList.setIsPrefer(0);
        songList.setIsHot(0);
        songList.setIsOfficial(0);
        songList.setIsPrivate(1);
        songList.setStatus(1);
        songListMapper.insert(songList);

        List<Long> songIds = request.getSongIds();
        if (songIds != null && !songIds.isEmpty()) {
            Set<Long> uniqueIds = new LinkedHashSet<Long>(songIds);
            Set<Long> validIds = songMapper.selectBatchIds(uniqueIds).stream()
                    .filter(song -> Integer.valueOf(1).equals(song.getStatus()))
                    .map(Song::getId)
                    .collect(Collectors.toSet());
            int sort = 0;
            for (Long songId : uniqueIds) {
                if (songId == null || !validIds.contains(songId)) {
                    continue;
                }
                PlayListSong relation = new PlayListSong();
                relation.setSongListId(songList.getId());
                relation.setSongId(songId);
                relation.setSort(++sort);
                playListSongMapper.insert(relation);
            }
        }

        List<FrontSongListResponse> responses =
                viewService.toResponses(Collections.singletonList(songListMapper.selectById(songList.getId())));
        return Result.ok(responses.isEmpty() ? null : responses.get(0));
    }

    /**
     * 向自己的歌单追加歌曲，已存在或无效歌曲自动跳过，返回新增数量。
     */
    @Transactional
    @PostMapping("/{id}/songs")
    public Result<Integer> addSongs(@PathVariable("id") Long id,
                                    @Valid @RequestBody AddSongsRequest request,
                                    Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        requireOwnedSongList(id, user);

        Set<Long> uniqueIds = request.getSongIds().stream()
                .filter(Objects::nonNull)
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
        Set<Long> existingIds = playListSongMapper.selectList(new QueryWrapper<PlayListSong>()
                        .eq("song_list_id", id)
                        .in("song_id", validIds)).stream()
                .map(PlayListSong::getSongId)
                .collect(Collectors.toSet());

        Integer maxSort = playListSongMapper.selectMaxSort(id);
        int sort = maxSort == null ? 0 : maxSort;
        int added = 0;
        for (Long songId : uniqueIds) {
            if (!validIds.contains(songId) || existingIds.contains(songId)) {
                continue;
            }
            PlayListSong relation = new PlayListSong();
            relation.setSongListId(id);
            relation.setSongId(songId);
            relation.setSort(++sort);
            playListSongMapper.insert(relation);
            added++;
        }
        return Result.ok(added);
    }

    /**
     * 修改自己的歌单：名称、封面、公开/私密。
     */
    @Transactional
    @PutMapping("/{id}")
    public Result<FrontSongListResponse> update(@PathVariable("id") Long id,
                                                @Valid @RequestBody UpdateSongListRequest request,
                                                Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        SongList songList = requireOwnedSongList(id, user);
        if (request.getName() != null) {
            String name = request.getName().trim();
            if (name.isEmpty()) {
                throw new BusinessException(400, "歌单名称不能为空");
            }
            songList.setName(name);
        }
        if (request.getPhoto() != null) {
            songList.setPhoto(request.getPhoto().trim());
        }
        if (request.getIsPrivate() != null) {
            songList.setIsPrivate(request.getIsPrivate());
        }
        songListMapper.updateById(songList);

        List<FrontSongListResponse> responses =
                viewService.toResponses(Collections.singletonList(songListMapper.selectById(id)));
        return Result.ok(responses.isEmpty() ? null : responses.get(0));
    }

    /**
     * 删除自己的歌单，歌曲关联与收藏记录由外键级联删除。
     */
    @Transactional
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        requireOwnedSongList(id, user);
        songListMapper.deleteById(id);
        return Result.ok();
    }

    /**
     * 从自己的歌单批量移除歌曲，返回移除数量。
     */
    @Transactional
    @PostMapping("/{id}/songs/batch/delete")
    public Result<Integer> removeSongs(@PathVariable("id") Long id,
                                       @Valid @RequestBody AddSongsRequest request,
                                       Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        requireOwnedSongList(id, user);

        Set<Long> songIds = request.getSongIds().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (songIds.isEmpty()) {
            return Result.ok(0);
        }
        int deleted = playListSongMapper.delete(new QueryWrapper<PlayListSong>()
                .eq("song_list_id", id)
                .in("song_id", songIds));
        return Result.ok(deleted);
    }

    /**
     * 上传歌单封面，返回可访问地址。
     */
    @PostMapping("/cover")
    public Result<String> uploadCover(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的封面图片");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException(400, "封面图片不能超过 5MB");
        }
        String extension = resolveImageExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp 图片");
        }
        try {
            Path directory = storageRoot().resolve("song-list-covers");
            Files.createDirectories(directory);
            String fileName = "playlist-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件名不合法");
            }
            file.transferTo(target.toFile());
            return Result.ok(joinPublicPath("song-list-covers", fileName));
        } catch (IOException ex) {
            log.error("歌单封面保存失败", ex);
            throw new BusinessException(500, "封面保存失败");
        }
    }

    /**
     * 收藏公开歌单，重复收藏幂等。
     */
    @Transactional
    @PostMapping("/{id}/collect")
    public Result<Void> collect(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        SongList songList = songListMapper.selectById(id);
        if (songList == null || !Integer.valueOf(1).equals(songList.getStatus())) {
            throw new BusinessException(404, "歌单不存在");
        }
        if (Integer.valueOf(1).equals(songList.getIsPrivate())) {
            throw new BusinessException(400, "私有歌单不可收藏");
        }
        if (songListCollectMapper.countByUserAndList(user.getId(), id) > 0) {
            return Result.ok();
        }
        SongListCollect collect = new SongListCollect();
        collect.setUserId(user.getId());
        collect.setSongListId(id);
        try {
            songListCollectMapper.insert(collect);
        } catch (DuplicateKeyException e) {
            return Result.ok();
        }
        songListMapper.incrementCollectCount(id);
        return Result.ok();
    }

    /**
     * 取消收藏歌单，未收藏时幂等。
     */
    @Transactional
    @DeleteMapping("/{id}/collect")
    public Result<Void> uncollect(@PathVariable("id") Long id, Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        int deleted = songListCollectMapper.delete(new QueryWrapper<SongListCollect>()
                .eq("user_id", user.getId())
                .eq("song_list_id", id));
        if (deleted > 0) {
            songListMapper.decrementCollectCount(id);
        }
        return Result.ok();
    }

    private SongList requireOwnedSongList(Long id, AppUser user) {
        SongList songList = songListMapper.selectById(id);
        if (songList == null || !Integer.valueOf(1).equals(songList.getStatus())) {
            throw new BusinessException(404, "歌单不存在");
        }
        if (!user.getId().equals(songList.getUserId())) {
            throw new BusinessException(403, "只能操作自己的歌单");
        }
        return songList;
    }

    private String resolveImageExtension(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null) {
            String type = contentType.toLowerCase();
            if ("image/jpeg".equals(type) || "image/jpg".equals(type)) {
                return "jpg";
            }
            if ("image/png".equals(type)) {
                return "png";
            }
            if ("image/gif".equals(type)) {
                return "gif";
            }
            if ("image/webp".equals(type)) {
                return "webp";
            }
            if (type.startsWith("image/")) {
                return null;
            }
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null) {
            int dotIndex = originalFilename.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < originalFilename.length() - 1) {
                String extension = originalFilename.substring(dotIndex + 1).toLowerCase();
                if ("jpeg".equals(extension)) {
                    return "jpg";
                }
                if ("jpg".equals(extension) || "png".equals(extension)
                        || "gif".equals(extension) || "webp".equals(extension)) {
                    return extension;
                }
            }
        }
        return null;
    }

    private Path storageRoot() {
        return Paths.get(storageRoot).toAbsolutePath().normalize();
    }

    private String normalizePublicPath() {
        String base = publicPath.startsWith("/") ? publicPath : "/" + publicPath;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private String joinPublicPath(String directory, String fileName) {
        return normalizePublicPath() + "/" + directory + "/" + fileName;
    }
}
