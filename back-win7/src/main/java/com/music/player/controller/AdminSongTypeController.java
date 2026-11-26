package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.entity.SongType;
import com.music.player.mapper.SongTypeMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/admin/song-types")
public class AdminSongTypeController extends BaseAdminCrudController<SongType> {

    public AdminSongTypeController(SongTypeMapper mapper) {
        super(mapper);
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("name");
    }

    @GetMapping("/options")
    public Result<List<SongType>> options() {
        QueryWrapper<SongType> wrapper = new QueryWrapper<SongType>();
        wrapper.select("id", "name").eq("status", 1).orderByAsc("id");
        return Result.ok(mapper.selectList(wrapper));
    }
}
