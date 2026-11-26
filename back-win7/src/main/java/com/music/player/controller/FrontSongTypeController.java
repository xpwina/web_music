package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.dto.FrontSongTypeResponse;
import com.music.player.entity.SongType;
import com.music.player.mapper.SongTypeMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 前台歌曲分类接口。
 */
@RestController
@RequestMapping("/api/song-types")
public class FrontSongTypeController {

    private final SongTypeMapper songTypeMapper;

    public FrontSongTypeController(SongTypeMapper songTypeMapper) {
        this.songTypeMapper = songTypeMapper;
    }

    @GetMapping
    public Result<List<FrontSongTypeResponse>> list() {
        List<SongType> types = songTypeMapper.selectList(new QueryWrapper<SongType>()
                .select("id", "name")
                .eq("status", 1)
                .orderByAsc("id"));
        List<FrontSongTypeResponse> responses = types.stream().map(type -> {
            FrontSongTypeResponse response = new FrontSongTypeResponse();
            response.setId(type.getId());
            response.setName(type.getName());
            return response;
        }).collect(Collectors.toList());
        return Result.ok(responses);
    }
}
