package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.music.player.dto.ArtistFetchResult;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 歌手获取：MP3 标签 / 文件名 -> LrcAPI / iTunes。全部失败时不写库，由前端显示“未知”。
 */
@Service
public class ArtistService {

    private static final Logger log = LoggerFactory.getLogger(ArtistService.class);

    private static final String ITUNES_SEARCH = "https://itunes.apple.com/search";
    private static final long MAX_AUDIO_BYTES = 50L * 1024 * 1024;
    private static final List<String> AUDIO_EXTENSIONS = Arrays.asList(
            "mp3", "flac", "m4a", "mp4", "ogg", "wav", "wma", "aac");

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SongMapper songMapper;
    private final String storageRoot;
    private final String publicPath;
    private final String userAgent;
    private final String lrcApiBase;

    public ArtistService(RestTemplate restTemplate,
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
    public ArtistFetchResult fetch(Long songId) {
        return fetch(songId, null);
    }

    /**
     * allowedText 非空时，外部接口返回的歌手必须出现在文件名中，避免匹配到翻唱歌手。
     */
    @Transactional
    public ArtistFetchResult fetch(Long songId, String allowedText) {
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new BusinessException(404, "歌曲不存在");
        }

        ArtistCandidate candidate = fromMp3(song);
        if (candidate == null && StringUtils.hasText(song.getAuthor())) {
            candidate = new ArtistCandidate("existing", song.getAuthor().trim());
        }
        if (candidate == null) {
            boolean cjk = containsCjk(song.getName());
            candidate = firstValid(cjk ? fromLrcApi(song) : fromItunes(song), allowedText);
            if (candidate == null) {
                candidate = firstValid(cjk ? fromItunes(song) : fromLrcApi(song), allowedText);
            }
        }

        if (candidate == null || !StringUtils.hasText(candidate.author)) {
            return new ArtistFetchResult("unknown", null);
        }
        if (!"existing".equals(candidate.source)) {
            songMapper.update(null, new LambdaUpdateWrapper<Song>()
                    .eq(Song::getId, songId)
                    .set(Song::getAuthor, candidate.author));
        }
        log.info("歌曲 {} 歌手获取成功，来源 {}，歌手 {}", songId, candidate.source, candidate.author);
        return new ArtistFetchResult(candidate.source, candidate.author);
    }

    private ArtistCandidate fromMp3(Song song) {
        if (!StringUtils.hasText(song.getLink())) {
            return null;
        }
        Path tempFile = null;
        try {
            Path audio = resolveLocalAudio(song.getLink());
            if (audio == null) {
                tempFile = downloadAudio(song.getLink(), detectExtension(song.getLink()));
                audio = tempFile;
            }
            if (audio != null) {
                AudioFile audioFile = AudioFileIO.read(audio.toFile());
                Tag tag = audioFile.getTag();
                if (tag != null) {
                    String artist = normalize(tag.getFirst(FieldKey.ARTIST));
                    if (artist == null) {
                        artist = normalize(tag.getFirst(FieldKey.ALBUM_ARTIST));
                    }
                    if (artist != null) {
                        return new ArtistCandidate("mp3", artist);
                    }
                }
            }
        } catch (Exception ex) {
            log.info("读取 MP3 歌手标签失败: {}", ex.getMessage());
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    // 临时文件清理失败不影响结果
                }
            }
        }
        return fromFileName(song);
    }

    private ArtistCandidate fromFileName(Song song) {
        String link = song.getLink();
        int queryIndex = link.indexOf('?');
        if (queryIndex >= 0) {
            link = link.substring(0, queryIndex);
        }
        int slashIndex = Math.max(link.lastIndexOf('/'), link.lastIndexOf('\\'));
        String fileName = slashIndex >= 0 ? link.substring(slashIndex + 1) : link;
        try {
            fileName = URLDecoder.decode(fileName, StandardCharsets.UTF_8.name());
        } catch (Exception ignored) {
            // 保留原文件名
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0) {
            fileName = fileName.substring(0, dotIndex);
        }
        for (String separator : new String[]{" - ", " -", "- "}) {
            int index = fileName.indexOf(separator);
            if (index <= 0) {
                continue;
            }
            String left = fileName.substring(0, index).trim();
            String right = fileName.substring(index + separator.length()).trim();
            if (matchesSong(right, song.getName())) {
                String artist = normalize(left);
                if (artist != null) {
                    return new ArtistCandidate("filename", artist);
                }
            }
            if (matchesSong(left, song.getName())) {
                String artist = normalize(right);
                if (artist != null) {
                    return new ArtistCandidate("filename", artist);
                }
            }
        }
        return null;
    }

    private List<ArtistCandidate> fromLrcApi(Song song) {
        List<ArtistCandidate> exact = new ArrayList<ArtistCandidate>();
        List<ArtistCandidate> others = new ArrayList<ArtistCandidate>();
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(lrcApiBase + "/jsonapi")
                    .queryParam("title", song.getName())
                    .build()
                    .encode()
                    .toUri();
            JsonNode root = readJson(uri, "lrcapi");
            if (root == null || !root.isArray()) {
                return exact;
            }
            for (JsonNode item : root) {
                String artist = normalize(extractArtist(item.path("artist")));
                if (artist == null) {
                    continue;
                }
                if (matchesSong(item.path("title").asText(""), song.getName())) {
                    exact.add(new ArtistCandidate("lrcapi", artist));
                } else {
                    others.add(new ArtistCandidate("lrcapi", artist));
                }
            }
        } catch (Exception ex) {
            log.info("LrcAPI 歌手查询失败: {}", ex.getMessage());
        }
        exact.addAll(others);
        return exact;
    }

    private List<ArtistCandidate> fromItunes(Song song) {
        List<ArtistCandidate> exact = new ArrayList<ArtistCandidate>();
        List<ArtistCandidate> others = new ArrayList<ArtistCandidate>();
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(ITUNES_SEARCH)
                    .queryParam("term", song.getName())
                    .queryParam("media", "music")
                    .queryParam("entity", "song")
                    .queryParam("limit", 10)
                    .build()
                    .encode()
                    .toUri();
            JsonNode root = readJson(uri, "itunes");
            if (root == null) {
                return exact;
            }
            JsonNode results = root.path("results");
            if (!results.isArray()) {
                return exact;
            }
            for (JsonNode item : results) {
                String artist = normalize(item.path("artistName").asText(null));
                if (artist == null) {
                    continue;
                }
                if (matchesSong(item.path("trackName").asText(""), song.getName())) {
                    exact.add(new ArtistCandidate("itunes", artist));
                } else {
                    others.add(new ArtistCandidate("itunes", artist));
                }
            }
        } catch (Exception ex) {
            log.info("iTunes 歌手查询失败: {}", ex.getMessage());
        }
        exact.addAll(others);
        return exact;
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
            log.info("歌手来源 {} 请求失败: {}", source, ex.getMessage());
            return null;
        }
    }

    private Path resolveLocalAudio(String link) {
        if (!StringUtils.hasText(link) || link.startsWith("http://") || link.startsWith("https://")) {
            return null;
        }
        Path root = storageRoot();
        String base = publicPath.startsWith("/") ? publicPath : "/" + publicPath;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (link.startsWith(base + "/")) {
            String relative = link.substring(base.length() + 1);
            Path candidate = root.resolve(relative).normalize();
            if (candidate.startsWith(root) && Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        try {
            Path direct = Paths.get(link);
            if (Files.isRegularFile(direct)) {
                return direct;
            }
            Path inStorage = root.resolve(link).normalize();
            if (inStorage.startsWith(root) && Files.isRegularFile(inStorage)) {
                return inStorage;
            }
        } catch (Exception ignored) {
            // 非法路径直接忽略
        }
        return null;
    }

    private Path downloadAudio(String link, String extension) {
        if (!link.startsWith("http://") && !link.startsWith("https://")) {
            return null;
        }
        Path tempFile = null;
        try {
            Path directory = storageRoot().resolve("tmp");
            Files.createDirectories(directory);
            tempFile = Files.createTempFile(directory, "artist-", "." + extension);
            final Path target = tempFile;
            restTemplate.execute(URI.create(link), HttpMethod.GET,
                    request -> request.getHeaders().set(HttpHeaders.USER_AGENT, userAgent),
                    response -> {
                        long total = 0;
                        try (InputStream in = response.getBody();
                             OutputStream out = Files.newOutputStream(target)) {
                            byte[] buffer = new byte[8192];
                            int length;
                            while ((length = in.read(buffer)) != -1) {
                                total += length;
                                if (total > MAX_AUDIO_BYTES) {
                                    throw new IOException("音频文件超过大小限制");
                                }
                                out.write(buffer, 0, length);
                            }
                        }
                        return null;
                    });
            return tempFile;
        } catch (Exception ex) {
            log.info("下载音频读取标签失败: {}", ex.getMessage());
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    // 临时文件清理失败不影响结果
                }
            }
            return null;
        }
    }

    private String detectExtension(String link) {
        try {
            String path = URI.create(link).getPath();
            if (path != null) {
                int dotIndex = path.lastIndexOf('.');
                if (dotIndex >= 0 && dotIndex < path.length() - 1) {
                    String extension = path.substring(dotIndex + 1).toLowerCase();
                    if (AUDIO_EXTENSIONS.contains(extension)) {
                        return extension;
                    }
                }
            }
        } catch (Exception ignored) {
            // 无法解析时按 mp3 处理
        }
        return "mp3";
    }

    private String extractArtist(JsonNode node) {
        if (node.isArray() && node.size() > 0) {
            return node.get(0).asText(null);
        }
        return node.asText(null);
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String cleaned = value.replace('\u0000', ' ').replace("\uFEFF", "").trim();
        if (!StringUtils.hasText(cleaned)) {
            return null;
        }
        String lower = cleaned.toLowerCase();
        if ("unknown".equals(lower) || "unknown artist".equals(lower)
                || "未知".equals(cleaned) || "未知歌手".equals(cleaned)) {
            return null;
        }
        return cleaned;
    }

    private boolean matchesSong(String candidate, String songName) {
        return StringUtils.hasText(candidate) && StringUtils.hasText(songName)
                && candidate.trim().equalsIgnoreCase(songName.trim());
    }

    private boolean containsCjk(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            Character.UnicodeScript script = Character.UnicodeScript.of(text.charAt(i));
            if (script == Character.UnicodeScript.HAN
                    || script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA
                    || script == Character.UnicodeScript.HANGUL) {
                return true;
            }
        }
        return false;
    }

    private ArtistCandidate firstValid(List<ArtistCandidate> candidates, String allowedText) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        if (!StringUtils.hasText(allowedText)) {
            return candidates.get(0);
        }
        String compactAllowed = compactName(allowedText);
        for (ArtistCandidate candidate : candidates) {
            if (StringUtils.hasText(candidate.author)
                    && compactAllowed.contains(compactName(candidate.author))) {
                return candidate;
            }
        }
        return null;
    }

    private String compactName(String value) {
        return value.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private Path storageRoot() {
        return Paths.get(storageRoot).toAbsolutePath().normalize();
    }

    private static class ArtistCandidate {
        private final String source;
        private final String author;

        private ArtistCandidate(String source, String author) {
            this.source = source;
            this.author = author;
        }
    }
}
