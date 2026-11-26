package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.SiteSettings;
import com.music.player.service.SiteSettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台公开的站点配置：网站名称、站点图标及各类缺省图。
 */
@RestController
@RequestMapping("/api/settings")
public class PublicSettingsController {

    private final SiteSettingsService settingsService;

    public PublicSettingsController(SiteSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public Result<SiteSettings> get() {
        return Result.ok(settingsService.get());
    }
}
