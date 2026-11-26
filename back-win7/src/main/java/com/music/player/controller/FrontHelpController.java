package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.entity.SystemHelp;
import com.music.player.mapper.SystemHelpMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台帮助内容接口。
 */
@RestController
@RequestMapping("/api/help")
public class FrontHelpController {

    private final SystemHelpMapper systemHelpMapper;

    public FrontHelpController(SystemHelpMapper systemHelpMapper) {
        this.systemHelpMapper = systemHelpMapper;
    }

    @GetMapping
    public Result<List<SystemHelp>> list() {
        List<SystemHelp> helps = systemHelpMapper.selectList(new QueryWrapper<SystemHelp>()
                .eq("status", 1)
                .orderByAsc("id"));
        return Result.ok(helps);
    }
}
