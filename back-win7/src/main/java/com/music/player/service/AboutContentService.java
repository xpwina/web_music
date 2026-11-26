package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.music.player.dto.AboutContent;
import com.music.player.entity.SystemConfig;
import com.music.player.mapper.SystemConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 关于页面内容配置，保存在 config 表中。
 */
@Service
public class AboutContentService {

    private static final String KEY_VERSION = "about_version";
    private static final String KEY_INTRO = "about_intro";
    private static final String KEY_FEATURES = "about_features";
    private static final String KEY_CONTACT = "about_contact";
    private static final String KEY_COPYRIGHT = "about_copyright";

    private static final String DEFAULT_VERSION = "1.0.0";
    private static final String DEFAULT_INTRO =
            "这是一个简洁的音乐播放应用，支持歌曲与歌单浏览、搜索、收藏、自建歌单、最近播放、用户关注以及消息通知等功能。";
    private static final String DEFAULT_FEATURES = String.join("\n",
            "歌曲、歌单、分类与搜索",
            "收藏歌曲与歌单",
            "创建并管理个人歌单",
            "最近播放与播放记忆",
            "用户主页、关注与消息通知");
    private static final String DEFAULT_CONTACT = "如遇到问题或有功能建议，可通过「帮助与反馈」提交意见，我们会尽快处理。";
    private static final String DEFAULT_COPYRIGHT = "© 2026 · All Rights Reserved";

    private final SystemConfigMapper configMapper;

    public AboutContentService(SystemConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    public AboutContent get() {
        AboutContent content = new AboutContent();
        content.setVersion(getValue(KEY_VERSION, DEFAULT_VERSION));
        content.setIntro(getValue(KEY_INTRO, DEFAULT_INTRO));
        content.setFeatures(getValue(KEY_FEATURES, DEFAULT_FEATURES));
        content.setContact(getValue(KEY_CONTACT, DEFAULT_CONTACT));
        content.setCopyright(getValue(KEY_COPYRIGHT, DEFAULT_COPYRIGHT));
        return content;
    }

    @Transactional
    public AboutContent save(AboutContent content) {
        upsert(KEY_VERSION, trim(content.getVersion()));
        upsert(KEY_INTRO, trim(content.getIntro()));
        upsert(KEY_FEATURES, trim(content.getFeatures()));
        upsert(KEY_CONTACT, trim(content.getContact()));
        upsert(KEY_COPYRIGHT, trim(content.getCopyright()));
        return get();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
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
}
