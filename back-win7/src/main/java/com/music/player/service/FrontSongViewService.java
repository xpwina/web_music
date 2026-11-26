package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.dto.FrontSongResponse;
import com.music.player.entity.AppUser;
import com.music.player.entity.Lrc;
import com.music.player.entity.Song;
import com.music.player.entity.SongType;
import com.music.player.entity.UserMusicCollect;
import com.music.player.mapper.LrcMapper;
import com.music.player.mapper.SongTypeMapper;
import com.music.player.mapper.UserMusicCollectMapper;
import com.music.player.dto.SiteSettings;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FrontSongViewService {

    private static final long MAX_LYRICS_BYTES = 1024L * 1024;

    private final LrcMapper lrcMapper;
    private final SongTypeMapper songTypeMapper;
    private final SiteSettingsService siteSettingsService;
    private final AppUserService appUserService;
    private final UserMusicCollectMapper collectMapper;
    private final String storageRoot;
    private final String publicPath;

    public FrontSongViewService(LrcMapper lrcMapper,
                                SongTypeMapper songTypeMapper,
                                SiteSettingsService siteSettingsService,
                                AppUserService appUserService,
                                UserMusicCollectMapper collectMapper,
                                @Value("${music.storage.root:./storage}") String storageRoot,
                                @Value("${music.storage.public-path:/files}") String publicPath) {
        this.lrcMapper = lrcMapper;
        this.songTypeMapper = songTypeMapper;
        this.siteSettingsService = siteSettingsService;
        this.appUserService = appUserService;
        this.collectMapper = collectMapper;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    /**
     * 列表与详情均返回歌词。
     */
    public List<FrontSongResponse> toResponses(List<Song> songs) {
        return build(songs, true);
    }

    /**
     * 详情场景：返回歌词文本。
     */
    public FrontSongResponse toDetail(Song song) {
        if (song == null) {
            return null;
        }
        List<FrontSongResponse> responses = build(Collections.singletonList(song), true);
        return responses.isEmpty() ? null : responses.get(0);
    }

    private List<FrontSongResponse> build(List<Song> songs, boolean includeLyrics) {
        if (songs == null || songs.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> typeIds = songs.stream()
                .map(Song::getTypeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Lrc> lrcMap = includeLyrics
                ? loadLrcMap(songs)
                : Collections.<Long, Lrc>emptyMap();
        Map<Long, String> typeNameMap = typeIds.isEmpty()
                ? Collections.<Long, String>emptyMap()
                : songTypeMapper.selectBatchIds(typeIds).stream()
                        .collect(Collectors.toMap(SongType::getId, SongType::getName));

        SiteSettings settings = siteSettingsService.get();
        String defaultSongCover = settings.getDefaultSongCover();

        Map<Long, String> lyricsCache = new HashMap<Long, String>();
        List<FrontSongResponse> responses = songs.stream().map(song -> {
            FrontSongResponse response = new FrontSongResponse();
            BeanUtils.copyProperties(song, response);
            if (!StringUtils.hasText(response.getPhoto()) && StringUtils.hasText(defaultSongCover)) {
                response.setPhoto(defaultSongCover);
            }
            if (song.getId() != null) {
                response.setPlayUrl("/api/songs/" + song.getId() + "/play");
            }
            if (song.getTypeId() != null) {
                response.setTypeName(typeNameMap.get(song.getTypeId()));
            }
            if (includeLyrics && song.getLrcId() != null) {
                String lyrics = lyricsCache.get(song.getLrcId());
                if (lyrics == null) {
                    lyrics = readLyrics(lrcMap.get(song.getLrcId()));
                    if (lyrics != null) {
                        lyricsCache.put(song.getLrcId(), lyrics);
                    }
                }
                response.setLyrics(lyrics);
            }
            return response;
        }).collect(Collectors.toList());
        fillCollected(responses);
        return responses;
    }

    /**
     * 填充当前登录用户的收藏状态，未登录时统一为 false。
     */
    private void fillCollected(List<FrontSongResponse> responses) {
        if (responses.isEmpty()) {
            return;
        }
        Set<Long> songIds = responses.stream()
                .map(FrontSongResponse::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> collectedIds = Collections.emptySet();
        AppUser user = currentUser();
        if (user != null && !songIds.isEmpty()) {
            collectedIds = collectMapper.selectList(new QueryWrapper<UserMusicCollect>()
                            .select("song_id")
                            .eq("user_id", user.getId())
                            .in("song_id", songIds)).stream()
                    .map(UserMusicCollect::getSongId)
                    .collect(Collectors.toSet());
        }
        for (FrontSongResponse response : responses) {
            response.setIsCollected(collectedIds.contains(response.getId()));
        }
    }

    private AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return null;
        }
        return appUserService.getByUsername(authentication.getName());
    }

    private Map<Long, Lrc> loadLrcMap(List<Song> songs) {
        Set<Long> lrcIds = songs.stream()
                .map(Song::getLrcId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (lrcIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return lrcMapper.selectBatchIds(lrcIds).stream()
                .collect(Collectors.toMap(Lrc::getId, Function.identity()));
    }

    public Page<FrontSongResponse> toPage(Page<Song> page) {
        Page<FrontSongResponse> result = new Page<FrontSongResponse>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toResponses(page.getRecords()));
        return result;
    }

    private String readLyrics(Lrc lrc) {
        if (lrc == null || !StringUtils.hasText(lrc.getPath())) {
            return null;
        }
        if (lrc.getStatus() != null && !Integer.valueOf(1).equals(lrc.getStatus())) {
            return null;
        }
        Path file = resolveFile(lrc.getPath());
        if (file == null) {
            return null;
        }
        try {
            if (Files.size(file) > MAX_LYRICS_BYTES) {
                return null;
            }
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
                return text.substring(1);
            }
            return text;
        } catch (IOException ex) {
            return null;
        }
    }

    private Path resolveFile(String path) {
        Path root = storageRoot();
        String base = normalizePublicPath();
        Path candidate;
        if (path.startsWith(base + "/")) {
            candidate = root.resolve(path.substring(base.length() + 1)).normalize();
        } else if (!path.startsWith("/") && !path.startsWith("\\")) {
            candidate = root.resolve(path).normalize();
        } else {
            return null;
        }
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
