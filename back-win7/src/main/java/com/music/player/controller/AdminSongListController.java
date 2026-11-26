package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.music.player.common.Result;
import com.music.player.dto.SongBatchRequest;
import com.music.player.entity.PlayListSong;
import com.music.player.entity.Song;
import com.music.player.entity.SongList;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.PlayListSongMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.service.UserMessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/song-lists")
public class AdminSongListController extends BaseAdminCrudController<SongList> {

    private static final Logger log = LoggerFactory.getLogger(AdminSongListController.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final PlayListSongMapper playListSongMapper;
    private final UserMessageService userMessageService;
    private final String storageRoot;
    private final String publicPath;

    public AdminSongListController(SongListMapper mapper,
                                   PlayListSongMapper playListSongMapper,
                                   UserMessageService userMessageService,
                                   @Value("${music.storage.root:./storage}") String storageRoot,
                                   @Value("${music.storage.public-path:/files}") String publicPath) {
        super(mapper);
        this.playListSongMapper = playListSongMapper;
        this.userMessageService = userMessageService;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    /**
     * 更新歌单；用户歌单被设为推荐或热门时给所属用户发送消息。
     */
    @Override
    public Result<SongList> update(@PathVariable Long id, @Valid @RequestBody SongList entity) {
        SongList before = mapper.selectById(id);
        Result<SongList> result = super.update(id, entity);
        SongList after = result.getData();
        if (before != null && after != null) {
            Long ownerId = after.getUserId();
            if (ownerId != null && ownerId > 0) {
                if (!isEnabled(before.getIsPrefer()) && isEnabled(after.getIsPrefer())) {
                    userMessageService.send(ownerId, UserMessageService.TYPE_SONG_LIST_PREFER,
                            "歌单被推荐",
                            "你的歌单《" + after.getName() + "》已被设为推荐歌单，快去看看吧");
                }
                if (!isEnabled(before.getIsHot()) && isEnabled(after.getIsHot())) {
                    userMessageService.send(ownerId, UserMessageService.TYPE_SONG_LIST_HOT,
                            "歌单被设为热门",
                            "你的歌单《" + after.getName() + "》已被设为热门歌单，快去看看吧");
                }
            }
        }
        return result;
    }

    private boolean isEnabled(Integer value) {
        return Integer.valueOf(1).equals(value);
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("name");
    }

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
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

    @GetMapping("/{id}/song-ids")
    public Result<List<Long>> songIds(@PathVariable Long id) {
        requireSongList(id);
        List<Long> ids = playListSongMapper.selectList(new QueryWrapper<PlayListSong>()
                .select("song_id")
                .eq("song_list_id", id)
                .orderByAsc("sort")
                .orderByAsc("id"))
                .stream()
                .map(PlayListSong::getSongId)
                .collect(Collectors.toList());
        return Result.ok(ids);
    }

    @GetMapping("/{id}/songs")
    public Result<List<Song>> songs(@PathVariable Long id) {
        requireSongList(id);
        return Result.ok(playListSongMapper.selectAllSongsBySongListId(id));
    }

    @PostMapping("/{id}/songs")
    public Result<Integer> addSongs(@PathVariable Long id, @Valid @RequestBody SongBatchRequest request) {
        requireSongList(id);
        Set<Long> existingIds = playListSongMapper.selectList(new QueryWrapper<PlayListSong>()
                .select("song_id")
                .eq("song_list_id", id))
                .stream()
                .map(PlayListSong::getSongId)
                .collect(Collectors.toSet());

        Integer maxSort = playListSongMapper.selectMaxSort(id);
        int sort = maxSort == null ? 0 : maxSort;
        int added = 0;
        for (Long songId : new LinkedHashSet<Long>(request.getIds())) {
            if (songId == null || existingIds.contains(songId)) {
                continue;
            }
            PlayListSong relation = new PlayListSong();
            relation.setSongListId(id);
            relation.setSongId(songId);
            relation.setSort(++sort);
            playListSongMapper.insert(relation);
            existingIds.add(songId);
            added++;
        }
        return Result.ok(added);
    }

    @PostMapping("/{id}/songs/batch/delete")
    public Result<Integer> removeSongs(@PathVariable Long id, @Valid @RequestBody SongBatchRequest request) {
        requireSongList(id);
        int deleted = playListSongMapper.delete(new QueryWrapper<PlayListSong>()
                .eq("song_list_id", id)
                .in("song_id", request.getIds()));
        return Result.ok(deleted);
    }

    @PutMapping("/{id}/songs/sort")
    public Result<Integer> sortSongs(@PathVariable Long id, @Valid @RequestBody SongBatchRequest request) {
        requireSongList(id);
        List<Long> songIds = request.getIds();
        int updated = 0;
        for (int i = 0; i < songIds.size(); i++) {
            updated += playListSongMapper.update(null, new LambdaUpdateWrapper<PlayListSong>()
                    .eq(PlayListSong::getSongListId, id)
                    .eq(PlayListSong::getSongId, songIds.get(i))
                    .set(PlayListSong::getSort, i + 1));
        }
        return Result.ok(updated);
    }

    private void requireSongList(Long id) {
        if (mapper.selectById(id) == null) {
            throw new BusinessException(404, "歌单不存在");
        }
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
