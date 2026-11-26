package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.entity.AppUser;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import com.music.player.mapper.UserMusicPlayMapper;
import com.music.player.service.AppUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 前台播放接口：必须携带前台用户 Authorization 头，支持 Range 拖动。
 */
@RestController
@RequestMapping("/api/songs")
public class FrontSongPlayController {

    private final SongMapper songMapper;
    private final AppUserService appUserService;
    private final UserMusicPlayMapper userMusicPlayMapper;
    private final String storageRoot;
    private final String publicPath;

    public FrontSongPlayController(SongMapper songMapper,
                                   AppUserService appUserService,
                                   UserMusicPlayMapper userMusicPlayMapper,
                                   @Value("${music.storage.root:./storage}") String storageRoot,
                                   @Value("${music.storage.public-path:/files}") String publicPath) {
        this.songMapper = songMapper;
        this.appUserService = appUserService;
        this.userMusicPlayMapper = userMusicPlayMapper;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    @GetMapping("/{id}/play")
    public ResponseEntity<StreamingResponseBody> play(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader)
            throws IOException {
        Song song = songMapper.selectById(id);
        if (song == null || !Integer.valueOf(1).equals(song.getStatus())) {
            throw new BusinessException(404, "歌曲不存在或已下架");
        }
        String link = song.getLink();
        if (!StringUtils.hasText(link)) {
            throw new BusinessException(404, "歌曲暂无音频");
        }
        if (link.startsWith("http://") || link.startsWith("https://")) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(link)).build();
        }

        Path file = resolveLocalAudio(link);
        if (file == null) {
            throw new BusinessException(404, "音频文件不存在");
        }

        long length = Files.size(file);
        MediaType mediaType = MediaTypeFactory.getMediaType(file.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        if (!StringUtils.hasText(rangeHeader)) {
            StreamingResponseBody body = outputStream -> {
                try (InputStream in = Files.newInputStream(file)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, read);
                    }
                }
            };
            return ResponseEntity.ok()
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .contentType(mediaType)
                    .contentLength(length)
                    .body(body);
        }

        List<HttpRange> ranges;
        try {
            ranges = HttpRange.parseRanges(rangeHeader);
        } catch (IllegalArgumentException ex) {
            return rangeNotSatisfiable(length);
        }
        if (ranges.isEmpty()) {
            return rangeNotSatisfiable(length);
        }

        HttpRange range = ranges.get(0);
        long start;
        long end;
        try {
            start = range.getRangeStart(length);
            end = range.getRangeEnd(length);
        } catch (IllegalArgumentException ex) {
            return rangeNotSatisfiable(length);
        }
        if (start >= length || start > end) {
            return rangeNotSatisfiable(length);
        }

        long rangeLength = end - start + 1;
        long rangeStart = start;
        StreamingResponseBody body = outputStream -> {
            try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                raf.seek(rangeStart);
                byte[] buffer = new byte[8192];
                long remaining = rangeLength;
                while (remaining > 0) {
                    int read = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                    if (read == -1) {
                        break;
                    }
                    outputStream.write(buffer, 0, read);
                    remaining -= read;
                }
            }
        };
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + length)
                .contentType(mediaType)
                .contentLength(rangeLength)
                .body(body);
    }

    /**
     * 记录一次播放：歌曲开始播放时由前端调用；登录用户同时记录最近播放。
     */
    @PostMapping("/{id}/play")
    public Result<Void> recordPlay(@PathVariable Long id, Authentication authentication) {
        Song song = songMapper.selectById(id);
        if (song == null || !Integer.valueOf(1).equals(song.getStatus())) {
            throw new BusinessException(404, "歌曲不存在或已下架");
        }
        songMapper.incrementPlayCount(id);

        if (authentication != null
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.isAuthenticated()) {
            AppUser user = appUserService.getByUsername(authentication.getName());
            if (user != null) {
                userMusicPlayMapper.touch(user.getId(), id);
            }
        }
        return Result.ok();
    }

    private ResponseEntity<StreamingResponseBody> rangeNotSatisfiable(long length) {
        return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */" + length)
                .build();
    }

    private Path resolveLocalAudio(String link) {
        Path root = storageRoot();
        String base = normalizePublicPath();
        if (link.startsWith(base + "/")) {
            Path candidate = root.resolve(link.substring(base.length() + 1)).normalize();
            return candidate.startsWith(root) && Files.isRegularFile(candidate) ? candidate : null;
        }
        if (link.startsWith("/") || link.startsWith("\\")) {
            return null;
        }
        Path candidate = root.resolve(link).normalize();
        return candidate.startsWith(root) && Files.isRegularFile(candidate) ? candidate : null;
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
}
