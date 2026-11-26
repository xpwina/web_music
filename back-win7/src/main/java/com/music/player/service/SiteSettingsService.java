package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.music.player.dto.SiteSettings;
import com.music.player.entity.SystemConfig;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.SystemConfigMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * 固定配置项：site_name（网站名称）、site_logo（站点图标）。
 */
@Service
public class SiteSettingsService {

    private static final Logger log = LoggerFactory.getLogger(SiteSettingsService.class);

    private static final String KEY_SITE_NAME = "site_name";
    private static final String KEY_SITE_LOGO = "site_logo";
    private static final String KEY_DEFAULT_SONG_COVER = "default_song_cover";
    private static final String KEY_DEFAULT_SONG_LIST_COVER = "default_song_list_cover";
    private static final String KEY_DEFAULT_USER_AVATAR = "default_user_avatar";
    private static final String KEY_ICP_NUMBER = "icp_number";
    private static final String KEY_ICP_LINK = "icp_link";
    private static final String DEFAULT_SITE_NAME = "音乐播放器";
    private static final long MAX_LOGO_BYTES = 5L * 1024 * 1024;

    private final SystemConfigMapper configMapper;
    private final String storageRoot;
    private final String publicPath;

    public SiteSettingsService(SystemConfigMapper configMapper,
                               @Value("${music.storage.root:./storage}") String storageRoot,
                               @Value("${music.storage.public-path:/files}") String publicPath) {
        this.configMapper = configMapper;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    public SiteSettings get() {
        SiteSettings settings = new SiteSettings();
        settings.setSiteName(getValue(KEY_SITE_NAME, DEFAULT_SITE_NAME));
        settings.setSiteLogo(getValue(KEY_SITE_LOGO, ""));
        settings.setDefaultSongCover(getValue(KEY_DEFAULT_SONG_COVER, ""));
        settings.setDefaultSongListCover(getValue(KEY_DEFAULT_SONG_LIST_COVER, ""));
        settings.setDefaultUserAvatar(getValue(KEY_DEFAULT_USER_AVATAR, ""));
        settings.setIcpNumber(getValue(KEY_ICP_NUMBER, ""));
        settings.setIcpLink(getValue(KEY_ICP_LINK, ""));
        return settings;
    }

    @Transactional
    public SiteSettings save(SiteSettings settings) {
        String oldLogo = getValue(KEY_SITE_LOGO, "");
        String oldSongCover = getValue(KEY_DEFAULT_SONG_COVER, "");
        String oldSongListCover = getValue(KEY_DEFAULT_SONG_LIST_COVER, "");
        String oldUserAvatar = getValue(KEY_DEFAULT_USER_AVATAR, "");

        String siteName = settings.getSiteName().trim();
        String siteLogo = trim(settings.getSiteLogo());
        String songCover = trim(settings.getDefaultSongCover());
        String songListCover = trim(settings.getDefaultSongListCover());
        String userAvatar = trim(settings.getDefaultUserAvatar());
        String icpNumber = trim(settings.getIcpNumber());
        String icpLink = trim(settings.getIcpLink());

        upsert(KEY_SITE_NAME, siteName);
        upsert(KEY_SITE_LOGO, siteLogo);
        upsert(KEY_DEFAULT_SONG_COVER, songCover);
        upsert(KEY_DEFAULT_SONG_LIST_COVER, songListCover);
        upsert(KEY_DEFAULT_USER_AVATAR, userAvatar);
        upsert(KEY_ICP_NUMBER, icpNumber);
        upsert(KEY_ICP_LINK, icpLink);

        deleteIfChanged(oldLogo, siteLogo);
        deleteIfChanged(oldSongCover, songCover);
        deleteIfChanged(oldSongListCover, songListCover);
        deleteIfChanged(oldUserAvatar, userAvatar);

        log.info("站点配置保存成功，网站名称 {}，站点图标 {}，歌曲缺省图 {}，歌单缺省图 {}，用户缺省头像 {}，备案号 {}",
                siteName, siteLogo, songCover, songListCover, userAvatar, icpNumber);
        return get();
    }

    /**
     * 上传缺省图
     *
     * @param type song-cover 歌曲封面，song-list-cover 歌单封面，user-avatar 用户头像
     */
    public String uploadDefaultImage(String type, MultipartFile file) {
        String prefix;
        if ("song-cover".equals(type)) {
            prefix = "song-cover";
        } else if ("song-list-cover".equals(type)) {
            prefix = "song-list-cover";
        } else if ("user-avatar".equals(type)) {
            prefix = "user-avatar";
        } else {
            throw new BusinessException(400, "不支持的缺省图类型");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_LOGO_BYTES) {
            throw new BusinessException(400, "图片大小不能超过 5MB");
        }
        String extension = resolveImageExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp 图片");
        }
        try {
            Path directory = storageRoot().resolve("defaults");
            Files.createDirectories(directory);
            String fileName = prefix + "-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件名不合法");
            }
            file.transferTo(target.toFile());
            return joinPublicPath("defaults", fileName);
        } catch (IOException ex) {
            log.error("缺省图保存失败", ex);
            throw new BusinessException(500, "缺省图保存失败");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private void deleteIfChanged(String oldPath, String newPath) {
        if (!oldPath.equals(newPath)) {
            deletePublicFile(oldPath);
        }
    }

    public String uploadLogo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_LOGO_BYTES) {
            throw new BusinessException(400, "图片大小不能超过 5MB");
        }
        String extension = resolveImageExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp 图片");
        }
        try {
            Path directory = storageRoot().resolve("branding");
            Files.createDirectories(directory);
            String fileName = "logo-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件名不合法");
            }
            file.transferTo(target.toFile());
            return joinPublicPath("branding", fileName);
        } catch (IOException ex) {
            log.error("站点图标保存失败", ex);
            throw new BusinessException(500, "图标保存失败");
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

    private String getValue(String key, String defaultValue) {
        SystemConfig config = find(key);
        if (config == null || config.getConfigValue() == null) {
            return defaultValue;
        }
        return config.getConfigValue();
    }

    private SystemConfig find(String key) {
        return configMapper.selectOne(new QueryWrapper<SystemConfig>()
                .eq("config_key", key)
                .last("LIMIT 1"));
    }

    private void upsert(String key, String value) {
        SystemConfig existing = find(key);
        if (existing == null) {
            SystemConfig config = new SystemConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            configMapper.insert(config);
        } else {
            configMapper.update(null, new LambdaUpdateWrapper<SystemConfig>()
                    .eq(SystemConfig::getId, existing.getId())
                    .set(SystemConfig::getConfigValue, value));
        }
    }

    private void deletePublicFile(String path) {
        if (!StringUtils.hasText(path)) {
            return;
        }
        String base = normalizePublicPath();
        if (!path.startsWith(base + "/branding/") && !path.startsWith(base + "/defaults/")) {
            return;
        }
        String relative = path.substring(base.length() + 1);
        Path root = storageRoot();
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.info("旧配置文件删除失败: {}", ex.getMessage());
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
