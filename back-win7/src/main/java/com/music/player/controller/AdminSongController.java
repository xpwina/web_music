package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.music.player.common.Result;
import com.music.player.dto.SongBatchRequest;
import com.music.player.entity.Song;
import com.music.player.mapper.SongMapper;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/admin/songs")
public class AdminSongController extends BaseAdminCrudController<Song> {

    public AdminSongController(SongMapper mapper) {
        super(mapper);
    }

    @Override
    protected List<String> searchFields() {
        return Arrays.asList("name", "author");
    }

    @PostMapping("/batch/delete")
    public Result<Integer> batchDelete(@Valid @RequestBody SongBatchRequest request) {
        return Result.ok(mapper.deleteBatchIds(request.getIds()));
    }

    @PutMapping("/batch/type")
    public Result<Integer> batchUpdateType(@Valid @RequestBody SongBatchRequest request) {
        int updated = mapper.update(null, new LambdaUpdateWrapper<Song>()
                .in(Song::getId, request.getIds())
                .set(Song::getTypeId, request.getTypeId()));
        return Result.ok(updated);
    }
}
