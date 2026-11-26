package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.music.player.entity.Song;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SongMapper;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 后台上传音乐：保存音频、读取 MP3 标签、创建歌曲并自动补全歌手/歌词/封面。
 */
@Service
public class SongUploadService {

    private static final Logger log = LoggerFactory.getLogger(SongUploadService.class);

    private static final long MAX_AUDIO_BYTES = 50L * 1024 * 1024;
    private static final long MAX_COVER_BYTES = 10L * 1024 * 1024;
    private static final List<String> AUDIO_EXTENSIONS = Arrays.asList(
            "mp3", "flac", "m4a", "wav", "ogg");

    private final SongMapper songMapper;
    private final SongEnrichService songEnrichService;
    private final String storageRoot;
    private final String publicPath;

    public SongUploadService(SongMapper songMapper,
                             SongEnrichService songEnrichService,
                             @Value("${music.storage.root:./storage}") String storageRoot,
                             @Value("${music.storage.public-path:/files}") String publicPath) {
        this.songMapper = songMapper;
        this.songEnrichService = songEnrichService;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    public Song upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的音乐文件");
        }
        if (file.getSize() > MAX_AUDIO_BYTES) {
            throw new BusinessException(400, "音乐文件不能超过 50MB");
        }
        String extension = resolveAudioExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 mp3、flac、m4a、wav、ogg 音频");
        }

        String originalBaseName = baseName(file.getOriginalFilename());
        Path directory = storageRoot().resolve("audio");
        String fileName = "audio-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = directory.resolve(fileName);
        try {
            Files.createDirectories(directory);
            file.transferTo(target.toFile());
        } catch (IOException ex) {
            log.error("音乐文件保存失败", ex);
            throw new BusinessException(500, "音乐文件保存失败");
        }

        Tag tag;
        try {
            tag = readTag(target);
        } catch (RuntimeException ex) {
            deleteQuietly(target);
            throw ex;
        }

        String title = clean(tag == null ? null : tag.getFirst(FieldKey.TITLE));
        String artist = cleanArtist(tag == null ? null : tag.getFirst(FieldKey.ARTIST));
        if (artist == null && tag != null) {
            artist = cleanArtist(tag.getFirst(FieldKey.ALBUM_ARTIST));
        }
        if (artist == null) {
            artist = cleanArtist(resolveFilenameArtist(originalBaseName, title));
        }
        if (title == null) {
            title = clean(originalBaseName);
        }
        if (title == null) {
            title = "未知";
        }

        Song song = new Song();
        song.setName(title);
        song.setAuthor(artist);
        song.setLink(joinPublicPath("audio", fileName));
        song.setPlayCount(0L);
        song.setCollectCount(0);
        song.setIsPrefer(0);
        song.setIsHot(0);
        song.setCanDownload(0);
        song.setStatus(1);
        try {
            songMapper.insert(song);
        } catch (RuntimeException ex) {
            deleteQuietly(target);
            throw ex;
        }

        boolean embeddedCover = saveEmbeddedCover(tag, song.getId());
        songEnrichService.enrich(song.getId(), originalBaseName, artist == null, !embeddedCover);
        log.info("歌曲上传完成，id {}，名称 {}，歌手 {}，已提交后台补全信息",
                song.getId(), title, artist);
        return songMapper.selectById(song.getId());
    }

    private Tag readTag(Path file) {
        try {
            AudioFile audioFile = AudioFileIO.read(file.toFile());
            return audioFile.getTag();
        } catch (Exception ex) {
            log.info("音频标签解析失败: {}", ex.getMessage());
            throw new BusinessException(400, "无法解析音频文件，请确认文件格式");
        }
    }

    private boolean saveEmbeddedCover(Tag tag, Long songId) {
        if (tag == null) {
            return false;
        }
        try {
            Artwork artwork = tag.getFirstArtwork();
            if (artwork == null) {
                return false;
            }
            byte[] data = artwork.getBinaryData();
            if (data == null || data.length < 512 || data.length > MAX_COVER_BYTES) {
                return false;
            }
            String extension = detectImageExtension(data);
            if (extension == null) {
                return false;
            }
            Path directory = storageRoot().resolve("covers");
            Files.createDirectories(directory);
            String fileName = "song-" + songId + "." + extension;
            Files.write(directory.resolve(fileName), data);
            songMapper.update(null, new LambdaUpdateWrapper<Song>()
                    .eq(Song::getId, songId)
                    .set(Song::getPhoto, joinPublicPath("covers", fileName)));
            return true;
        } catch (Exception ex) {
            log.info("内嵌封面保存失败: {}", ex.getMessage());
            return false;
        }
    }

    private String resolveAudioExtension(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.hasText(originalFilename)) {
            int dotIndex = originalFilename.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < originalFilename.length() - 1) {
                String extension = originalFilename.substring(dotIndex + 1).toLowerCase();
                if (AUDIO_EXTENSIONS.contains(extension)) {
                    return extension;
                }
            }
        }
        String contentType = file.getContentType();
        if (contentType != null) {
            String type = contentType.toLowerCase();
            if ("audio/mpeg".equals(type) || "audio/mp3".equals(type) || "audio/x-mpeg".equals(type)) {
                return "mp3";
            }
            if ("audio/flac".equals(type) || "audio/x-flac".equals(type)) {
                return "flac";
            }
            if ("audio/mp4".equals(type) || "audio/x-m4a".equals(type)) {
                return "m4a";
            }
            if ("audio/wav".equals(type) || "audio/x-wav".equals(type)) {
                return "wav";
            }
            if ("audio/ogg".equals(type)) {
                return "ogg";
            }
        }
        return null;
    }

    private String resolveFilenameArtist(String baseName, String tagTitle) {
        if (!StringUtils.hasText(baseName)) {
            return null;
        }
        String base = baseName.trim();

        // 约定格式：序号 歌名 歌手
        String[] tokens = base.split("\\s+");
        if (tokens.length == 3 && tokens[0].matches("\\d{1,4}")) {
            return tokens[2];
        }

        String normalized = base.replaceFirst("^\\d{1,4}[\\s._-]+", "").trim();
        String[] sides = splitTwoSides(normalized);
        if (sides == null || !StringUtils.hasText(tagTitle)) {
            return null;
        }
        if (sameName(sides[0], tagTitle)) {
            return sides[1];
        }
        if (sameName(sides[1], tagTitle)) {
            return sides[0];
        }
        return null;
    }

    private String[] splitTwoSides(String value) {
        String[] separators = {" - ", " — ", " – ", "—", "–", "_", "-", "."};
        for (String separator : separators) {
            int first = value.indexOf(separator);
            if (first <= 0) {
                continue;
            }
            if (value.indexOf(separator, first + separator.length()) >= 0) {
                continue;
            }
            String left = value.substring(0, first).trim();
            String right = value.substring(first + separator.length()).trim();
            if (StringUtils.hasText(left) && StringUtils.hasText(right)) {
                return new String[]{left, right};
            }
        }
        return null;
    }

    private boolean sameName(String left, String right) {
        return StringUtils.hasText(left) && StringUtils.hasText(right)
                && compactName(left).equals(compactName(right));
    }

    private String compactName(String value) {
        return value.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private String baseName(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "";
        }
        String name = originalFilename;
        int slashIndex = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slashIndex >= 0) {
            name = name.substring(slashIndex + 1);
        }
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex > 0) {
            name = name.substring(0, dotIndex);
        }
        return name.trim();
    }

    private String clean(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String cleaned = value.replace('\u0000', ' ').replace("\uFEFF", "").trim();
        return StringUtils.hasText(cleaned) ? cleaned : null;
    }

    private String cleanArtist(String value) {
        String cleaned = clean(value);
        if (cleaned == null) {
            return null;
        }
        String lower = cleaned.toLowerCase();
        if ("unknown".equals(lower) || "unknown artist".equals(lower)
                || "未知".equals(cleaned) || "未知歌手".equals(cleaned)) {
            return null;
        }
        return cleaned;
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

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 清理失败不影响主流程
        }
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
