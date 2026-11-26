package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.AboutContent;
import com.music.player.service.AboutContentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 后台关于页面内容配置。
 */
@RestController
@RequestMapping("/api/admin/about")
public class AdminAboutController {

    private final AboutContentService aboutContentService;

    public AdminAboutController(AboutContentService aboutContentService) {
        this.aboutContentService = aboutContentService;
    }

    @GetMapping
    public Result<AboutContent> get() {
        return Result.ok(aboutContentService.get());
    }

    @PutMapping
    public Result<AboutContent> save(@Valid @RequestBody AboutContent content) {
        return Result.ok(aboutContentService.save(content));
    }
}
