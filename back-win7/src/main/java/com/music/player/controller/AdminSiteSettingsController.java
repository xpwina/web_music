package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.SiteSettings;
import com.music.player.service.SiteSettingsService;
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

@RestController
@RequestMapping("/api/admin/settings")
public class AdminSiteSettingsController {

    private final SiteSettingsService settingsService;

    public AdminSiteSettingsController(SiteSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public Result<SiteSettings> get() {
        return Result.ok(settingsService.get());
    }

    @PutMapping
    public Result<SiteSettings> save(@Valid @RequestBody SiteSettings settings) {
        return Result.ok(settingsService.save(settings));
    }

    @PostMapping("/logo")
    public Result<String> uploadLogo(@RequestParam("file") MultipartFile file) {
        return Result.ok(settingsService.uploadLogo(file));
    }

    /**
     * 上传缺省图，type 取值：song-cover、song-list-cover、user-avatar
     */
    @PostMapping("/defaults/{type}")
    public Result<String> uploadDefaultImage(@PathVariable String type,
                                             @RequestParam("file") MultipartFile file) {
        return Result.ok(settingsService.uploadDefaultImage(type, file));
    }
}
