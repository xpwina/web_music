package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.music.player.dto.CoverFetchResult;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import com.music.player.util.ImageUtils;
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
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 封面抓取：LrcAPI -> iTunes Search -> MusicBrainz + Cover Art Archive，抓取成功后落盘并更新 song.photo。
 */
@Service
public class CoverService {

    private static final Logger log = LoggerFactory.getLogger(CoverService.class);

    private static final String ITUNES_SEARCH = "https://itunes.apple.com/search";
    private static final String MUSICBRAINZ_RECORDING = "https://musicbrainz.org/ws/2/recording/";
    private static final String COVER_ART_FRONT = "https://coverartarchive.org/release/%s/front-500";

    private static final long MIN_IMAGE_BYTES = 512L;
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MUSICBRAINZ_INTERVAL_MILLIS = 1100L;

    private static final Object MUSICBRAINZ_LOCK = new Object();
    private static long lastMusicBrainzRequest = 0L;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SongMapper songMapper;
    private final String storageRoot;
    private final String publicPath;
    private final String userAgent;
    private final String lrcApiBase;

    public CoverService(RestTemplate restTemplate,
                        ObjectMapper objectMapper,
                        SongMapper songMapper,
                        @Value("${music.storage.root:./storage}") String storageRoot,
                        @Value("${music.storage.public-path:/files}") String publicPath,
                        @Value("${music.fetch.user-agent:MusicPlayer/1.0}") String userAgent,
                        @Value("${music.fetch.lrcapi-base:https://api.lrc.cx}") String lrcApiBase) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.songMapper = songMapper;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
        this.userAgent = userAgent;
        this.lrcApiBase = lrcApiBase;
    }

    @Transactional
    public CoverFetchResult fetch(Long songId) {
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new BusinessException(404, "歌曲不存在");
        }

        CoverData cover = fromLrcApi(song);
        if (cover == null) {
            cover = fromItunes(song);
        }
        if (cover == null) {
            cover = fromMusicBrainz(song);
        }
        if (cover == null) {
            throw new BusinessException(404, "未找到可用封面，请检查歌曲名和歌手");
        }

        return persist(song, cover);
    }

    private CoverData fromLrcApi(Song song) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(lrcApiBase + "/cover")
                    .queryParam("title", song.getName());
            if (StringUtils.hasText(song.getAuthor())) {
                builder.queryParam("artist", song.getAuthor());
            }
            return toCoverData("lrcapi", fetchImage(builder.build().encode().toUri()));
        } catch (Exception ex) {
            log.info("LrcAPI 封面请求失败: {}", ex.getMessage());
            return null;
        }
    }

    private CoverData fromItunes(Song song) {
        try {
            StringBuilder term = new StringBuilder(song.getName());
            if (StringUtils.hasText(song.getAuthor())) {
                term.append(' ').append(song.getAuthor());
            }
            URI uri = UriComponentsBuilder.fromHttpUrl(ITUNES_SEARCH)
                    .queryParam("term", term.toString())
                    .queryParam("media", "music")
                    .queryParam("entity", "song")
                    .queryParam("limit", 5)
                    .build()
                    .encode()
                    .toUri();
            JsonNode root = readJson(uri, "itunes");
            if (root == null) {
                return null;
            }
            JsonNode results = root.path("results");
            if (!results.isArray()) {
                return null;
            }
            for (JsonNode item : results) {
                String artworkUrl = item.path("artworkUrl100").asText("");
                if (!StringUtils.hasText(artworkUrl)) {
                    continue;
                }
                String largeUrl = artworkUrl.contains("100x100bb")
                        ? artworkUrl.replace("100x100bb", "1000x1000bb")
                        : artworkUrl.replace("100x100", "1000x1000");
                CoverData cover = toCoverData("itunes", fetchImage(URI.create(largeUrl)));
                if (cover != null) {
                    return cover;
                }
            }
            return null;
        } catch (Exception ex) {
            log.info("iTunes 封面请求失败: {}", ex.getMessage());
            return null;
        }
    }

    private CoverData fromMusicBrainz(Song song) {
        try {
            StringBuilder query = new StringBuilder("recording:\"").append(song.getName()).append('"');
            if (StringUtils.hasText(song.getAuthor())) {
                query.append(" AND artist:\"").append(song.getAuthor()).append('"');
            }
            URI uri = UriComponentsBuilder.fromHttpUrl(MUSICBRAINZ_RECORDING)
                    .queryParam("query", query.toString())
                    .queryParam("fmt", "json")
                    .queryParam("limit", 3)
                    .build()
                    .encode()
                    .toUri();

            JsonNode root = readJsonWithThrottle(uri, "musicbrainz");
            if (root == null) {
                return null;
            }
            JsonNode recordings = root.path("recordings");
            if (!recordings.isArray()) {
                return null;
            }
            int attempts = 0;
            for (JsonNode recording : recordings) {
                JsonNode releases = recording.path("releases");
                if (!releases.isArray()) {
                    continue;
                }
                for (JsonNode release : releases) {
                    String releaseId = release.path("id").asText("");
                    if (!StringUtils.hasText(releaseId)) {
                        continue;
                    }
                    if (attempts++ >= 3) {
                        return null;
                    }
                    URI coverUri = URI.create(String.format(COVER_ART_FRONT, releaseId));
                    throttleMusicBrainz();
                    CoverData cover = toCoverData("musicbrainz", fetchImage(coverUri));
                    if (cover != null) {
                        return cover;
                    }
                }
            }
            return null;
        } catch (Exception ex) {
            log.info("MusicBrainz 封面请求失败: {}", ex.getMessage());
            return null;
        }
    }

    private JsonNode readJsonWithThrottle(URI uri, String source) {
        throttleMusicBrainz();
        return readJson(uri, source);
    }

    private JsonNode readJson(URI uri, String source) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.USER_AGENT, userAgent);
            headers.set(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET,
                    new HttpEntity<Void>(headers), byte[].class);
            byte[] body = response.getBody();
            if (body == null || body.length == 0) {
                return null;
            }
            return objectMapper.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            log.info("封面来源 {} 请求失败: {}", source, ex.getMessage());
            return null;
        }
    }

    private ResponseEntity<byte[]> fetchImage(URI uri) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.USER_AGENT, userAgent);
        headers.set(HttpHeaders.ACCEPT, "image/*");
        return restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<Void>(headers), byte[].class);
    }

    private CoverData toCoverData(String source, ResponseEntity<byte[]> response) {
        if (response == null) {
            return null;
        }
        byte[] body = response.getBody();
        if (body == null || body.length < MIN_IMAGE_BYTES || body.length > MAX_IMAGE_BYTES) {
            return null;
        }
        MediaType contentType = response.getHeaders().getContentType();
        if (contentType != null) {
            String type = contentType.getType();
            String subtype = contentType.getSubtype();
            boolean textual = "text".equalsIgnoreCase(type)
                    || (subtype != null && (subtype.contains("json") || subtype.contains("html")));
            if (textual) {
                return null;
            }
        }
        String extension = detectImageExtension(body);
        if (extension == null) {
            return null;
        }
        return new CoverData(source, body, extension);
    }

    private String detectImageExtension(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return "png";
        }
        if (bytes.length >= 6 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
            return "gif";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private CoverFetchResult persist(Song song, CoverData cover) {
        Long songId = song.getId();
        String fileName = "song-" + songId + "." + cover.extension;
        String publicFilePath = joinPublicPath("covers", fileName);
        Path directory = storageRoot().resolve("covers");

        // 下载后的封面统一处理为 512x512，无法处理时保留原图
        byte[] imageBytes = ImageUtils.resizeToSquare(cover.bytes, cover.extension, 512);
        if (imageBytes == null) {
            imageBytes = cover.bytes;
        }

        try {
            Files.createDirectories(directory);
            removeOldCovers(directory, "song-" + songId + ".", fileName);
            Files.write(directory.resolve(fileName), imageBytes);
        } catch (IOException ex) {
            log.error("封面文件写入失败", ex);
            throw new BusinessException(500, "封面文件保存失败");
        }

        songMapper.update(null, new LambdaUpdateWrapper<Song>()
                .eq(Song::getId, songId)
                .set(Song::getPhoto, publicFilePath));

        log.info("歌曲 {} 封面抓取成功，来源 {}，路径 {}", songId, cover.source, publicFilePath);
        return new CoverFetchResult(cover.source, publicFilePath);
    }

    private void removeOldCovers(Path directory, String prefix, String keepFileName) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, prefix + "*")) {
            for (Path path : stream) {
                if (!path.getFileName().toString().equals(keepFileName)) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private void throttleMusicBrainz() {
        synchronized (MUSICBRAINZ_LOCK) {
            long elapsed = System.currentTimeMillis() - lastMusicBrainzRequest;
            if (elapsed < MUSICBRAINZ_INTERVAL_MILLIS) {
                try {
                    Thread.sleep(MUSICBRAINZ_INTERVAL_MILLIS - elapsed);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
            lastMusicBrainzRequest = System.currentTimeMillis();
        }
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

    private static class CoverData {
        private final String source;
        private final byte[] bytes;
        private final String extension;

        private CoverData(String source, byte[] bytes, String extension) {
            this.source = source;
            this.bytes = bytes;
            this.extension = extension;
        }
    }
}
