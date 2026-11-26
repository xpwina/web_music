package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.music.player.dto.LyricsFetchResult;
import com.music.player.entity.Lrc;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.LrcMapper;
import com.music.player.mapper.SongMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 歌词抓取：LRCLIB -> LrcAPI -> Lyrics.ovh，抓取成功后落盘并更新 lrc/song 关联。
 */
@Service
public class LyricsService {

    private static final Logger log = LoggerFactory.getLogger(LyricsService.class);

    private static final String LRCLIB_GET = "https://lrclib.net/api/get";
    private static final String LRCLIB_SEARCH = "https://lrclib.net/api/search";
    private static final String LYRICS_OVH = "https://api.lyrics.ovh/v1";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SongMapper songMapper;
    private final LrcMapper lrcMapper;
    private final String storageRoot;
    private final String publicPath;
    private final String userAgent;
    private final String lrcApiBase;

    public LyricsService(RestTemplate restTemplate,
                         ObjectMapper objectMapper,
                         SongMapper songMapper,
                         LrcMapper lrcMapper,
                         @Value("${music.storage.root:./storage}") String storageRoot,
                         @Value("${music.storage.public-path:/files}") String publicPath,
                         @Value("${music.fetch.user-agent:MusicPlayer/1.0}") String userAgent,
                         @Value("${music.fetch.lrcapi-base:https://api.lrc.cx}") String lrcApiBase) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.songMapper = songMapper;
        this.lrcMapper = lrcMapper;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
        this.userAgent = userAgent;
        this.lrcApiBase = lrcApiBase;
    }

    @Transactional
    public LyricsFetchResult fetch(Long songId) {
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new BusinessException(404, "歌曲不存在");
        }

        Candidate candidate = fromLrclibGet(song);
        if (candidate == null) {
            candidate = fromLrclibSearch(song);
        }
        if (candidate == null) {
            candidate = fromLrcApi(song);
        }
        if (candidate == null) {
            candidate = fromLyricsOvh(song);
        }
        if (candidate == null) {
            throw new BusinessException(404, "未找到可用歌词，请检查歌曲名和歌手");
        }

        return persist(song, candidate);
    }

    private Candidate fromLrclibGet(Song song) {
        if (!StringUtils.hasText(song.getAuthor())) {
            return null;
        }
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(LRCLIB_GET)
                    .queryParam("track_name", song.getName())
                    .queryParam("artist_name", song.getAuthor());
            JsonNode root = readJson(builder.build().encode().toUri(), "lrclib");
            if (root == null) {
                return null;
            }
            Candidate candidate = candidate("lrclib", root.path("syncedLyrics").asText(null));
            if (candidate == null) {
                candidate = candidate("lrclib", root.path("plainLyrics").asText(null));
            }
            return candidate;
        } catch (Exception ex) {
            log.info("LRCLIB 精确匹配失败: {}", ex.getMessage());
            return null;
        }
    }

    private Candidate fromLrclibSearch(Song song) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(LRCLIB_SEARCH)
                    .queryParam("track_name", song.getName());
            if (StringUtils.hasText(song.getAuthor())) {
                builder.queryParam("artist_name", song.getAuthor());
            }
            JsonNode root = readJson(builder.build().encode().toUri(), "lrclib-search");
            if (root == null || !root.isArray()) {
                return null;
            }
            String plain = null;
            for (JsonNode item : root) {
                Candidate synced = candidate("lrclib", item.path("syncedLyrics").asText(null));
                if (synced != null) {
                    return synced;
                }
                if (plain == null) {
                    Candidate plainCandidate = candidate("lrclib", item.path("plainLyrics").asText(null));
                    if (plainCandidate != null) {
                        plain = plainCandidate.content;
                    }
                }
            }
            return plain == null ? null : new Candidate("lrclib", plain);
        } catch (Exception ex) {
            log.info("LRCLIB 搜索失败: {}", ex.getMessage());
            return null;
        }
    }

    private Candidate fromLrcApi(Song song) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(lrcApiBase + "/lyrics")
                    .queryParam("title", song.getName());
            if (StringUtils.hasText(song.getAuthor())) {
                builder.queryParam("artist", song.getAuthor());
            }
            String text = readText(builder.build().encode().toUri(), "lrcapi");
            return candidate("lrcapi", text);
        } catch (Exception ex) {
            log.info("LrcAPI 歌词请求失败: {}", ex.getMessage());
            return null;
        }
    }

    private Candidate fromLyricsOvh(Song song) {
        if (!StringUtils.hasText(song.getAuthor())) {
            return null;
        }
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(LYRICS_OVH)
                    .pathSegment(song.getAuthor(), song.getName())
                    .build()
                    .encode()
                    .toUri();
            JsonNode root = readJson(uri, "lyrics.ovh");
            if (root == null) {
                return null;
            }
            return candidate("lyrics.ovh", root.path("lyrics").asText(null));
        } catch (Exception ex) {
            log.info("Lyrics.ovh 歌词请求失败: {}", ex.getMessage());
            return null;
        }
    }

    private LyricsFetchResult persist(Song song, Candidate candidate) {
        Long songId = song.getId();
        String fileName = "song-" + songId + ".lrc";
        String publicFilePath = joinPublicPath("lyrics", fileName);
        Path directory = storageRoot().resolve("lyrics");

        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(fileName), candidate.content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            log.error("歌词文件写入失败", ex);
            throw new BusinessException(500, "歌词文件保存失败");
        }

        Long lrcId = song.getLrcId();
        Lrc existing = lrcId == null ? null : lrcMapper.selectById(lrcId);
        if (existing != null) {
            existing.setPath(publicFilePath);
            existing.setStatus(1);
            lrcMapper.updateById(existing);
            lrcId = existing.getId();
        } else {
            Lrc lrc = new Lrc();
            lrc.setPath(publicFilePath);
            lrc.setStatus(1);
            lrcMapper.insert(lrc);
            lrcId = lrc.getId();
        }

        songMapper.update(null, new LambdaUpdateWrapper<Song>()
                .eq(Song::getId, songId)
                .set(Song::getLrcId, lrcId));

        log.info("歌曲 {} 歌词抓取成功，来源 {}，路径 {}", songId, candidate.source, publicFilePath);
        return new LyricsFetchResult(candidate.source, publicFilePath, lrcId);
    }

    private JsonNode readJson(URI uri, String source) {
        try {
            byte[] body = request(uri, MediaType.APPLICATION_JSON_VALUE);
            if (body == null || body.length == 0) {
                return null;
            }
            return objectMapper.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            log.info("歌词来源 {} 请求失败: {}", source, ex.getMessage());
            return null;
        }
    }

    private String readText(URI uri, String source) {
        try {
            byte[] body = request(uri, MediaType.TEXT_PLAIN_VALUE + ", */*");
            if (body == null || body.length == 0) {
                return null;
            }
            return new String(body, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.info("歌词来源 {} 请求失败: {}", source, ex.getMessage());
            return null;
        }
    }

    private byte[] request(URI uri, String accept) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.USER_AGENT, userAgent);
        if (accept != null) {
            headers.set(HttpHeaders.ACCEPT, accept);
        }
        ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET,
                new HttpEntity<Void>(headers), byte[].class);
        return response.getBody();
    }

    private Candidate candidate(String source, String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String cleaned = text.replace("\uFEFF", "").trim();
        if (cleaned.length() < 5) {
            return null;
        }
        String lower = cleaned.toLowerCase();
        if (lower.startsWith("<") || lower.startsWith("{")) {
            return null;
        }
        return new Candidate(source, cleaned);
    }

    private Path storageRoot() {
        return Paths.get(storageRoot).toAbsolutePath().normalize();
    }

    private String joinPublicPath(String directory, String fileName) {
        String base = publicPath.startsWith("/") ? publicPath : "/" + publicPath;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + directory + "/" + fileName;
    }

    private static class Candidate {
        private final String source;
        private final String content;

        private Candidate(String source, String content) {
            this.source = source;
            this.content = content;
        }
    }
}
