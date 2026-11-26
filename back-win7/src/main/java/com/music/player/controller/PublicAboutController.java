package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.AboutContent;
import com.music.player.service.AboutContentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台关于页面内容。
 */
@RestController
@RequestMapping("/api/about")
public class PublicAboutController {

    private final AboutContentService aboutContentService;

    public PublicAboutController(AboutContentService aboutContentService) {
        this.aboutContentService = aboutContentService;
    }

    @GetMapping
    public Result<AboutContent> get() {
        return Result.ok(aboutContentService.get());
    }
}
