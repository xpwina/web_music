package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.entity.Banner;
import com.music.player.mapper.BannerMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台首页轮播图，仅返回启用状态。
 */
@RestController
@RequestMapping("/api/banners")
public class PublicBannerController {

    private final BannerMapper bannerMapper;

    public PublicBannerController(BannerMapper bannerMapper) {
        this.bannerMapper = bannerMapper;
    }

    @GetMapping
    public Result<List<Banner>> list() {
        return Result.ok(bannerMapper.selectList(new QueryWrapper<Banner>()
                .eq("status", 1)
                .orderByAsc("id")));
    }
}
