package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.dto.FrontHotSearchResponse;
import com.music.player.entity.HotSearch;
import com.music.player.mapper.HotSearchMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 前台热搜接口，推荐类型排在前面。
 */
@RestController
@RequestMapping("/api/hot-searches")
public class FrontHotSearchController {

    private final HotSearchMapper hotSearchMapper;

    public FrontHotSearchController(HotSearchMapper hotSearchMapper) {
        this.hotSearchMapper = hotSearchMapper;
    }

    @GetMapping
    public Result<List<FrontHotSearchResponse>> list() {
        List<HotSearch> hotSearches = hotSearchMapper.selectList(new QueryWrapper<HotSearch>()
                .eq("status", 1)
                .orderByDesc("type")
                .orderByAsc("sort")
                .orderByAsc("id"));
        List<FrontHotSearchResponse> responses = hotSearches.stream().map(item -> {
            FrontHotSearchResponse response = new FrontHotSearchResponse();
            response.setId(item.getId());
            response.setKeyword(item.getKeyword());
            response.setType(item.getType());
            response.setSort(item.getSort());
            return response;
        }).collect(Collectors.toList());
        return Result.ok(responses);
    }
}
