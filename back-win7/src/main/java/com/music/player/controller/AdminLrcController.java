package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.common.Result;
import com.music.player.entity.Lrc;
import com.music.player.entity.Song;
import com.music.player.mapper.LrcMapper;
import com.music.player.mapper.SongMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/lrcs")
public class AdminLrcController extends BaseAdminCrudController<Lrc> {

    private final SongMapper songMapper;

    public AdminLrcController(LrcMapper mapper, SongMapper songMapper) {
        super(mapper);
        this.songMapper = songMapper;
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("path");
    }

    /**
     * 歌词ID与使用该歌词的歌曲名称映射。
     */
    @GetMapping("/song-names")
    public Result<Map<Long, String>> songNames() {
        List<Song> songs = songMapper.selectList(new QueryWrapper<Song>()
                .select("lrc_id", "name")
                .isNotNull("lrc_id")
                .orderByAsc("id"));
        Map<Long, List<String>> grouped = new LinkedHashMap<>();
        for (Song song : songs) {
            if (song.getLrcId() == null || song.getName() == null) {
                continue;
            }
            grouped.computeIfAbsent(song.getLrcId(), key -> new ArrayList<>()).add(song.getName());
        }
        Map<Long, String> result = new LinkedHashMap<>();
        grouped.forEach((lrcId, names) -> result.put(lrcId, String.join("、", names)));
        return Result.ok(result);
    }

    @GetMapping("/options")
    public Result<List<Lrc>> options() {
        QueryWrapper<Lrc> wrapper = new QueryWrapper<Lrc>();
        wrapper.select("id", "path").eq("status", 1).orderByAsc("id");
        return Result.ok(mapper.selectList(wrapper));
    }
}
