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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/admin/songs")
public class AdminSongController extends BaseAdminCrudController<Song> {

    /** 允许出现在歌曲名称中的中文标点 */
    private static final String CHINESE_PUNCTUATIONS = "，。！？；：、（）【】《》〈〉「」『』“”‘’…—–•～·";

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

    /**
     * 清理名称不是中文或英文的歌曲（乱码歌曲）。
     *
     * @param dryRun true 时只返回匹配数量，不执行删除
     */
    @PostMapping("/clean-invalid")
    public Result<Integer> cleanInvalid(@RequestParam(defaultValue = "false") boolean dryRun) {
        List<Song> songs = mapper.selectList(null);
        List<Long> ids = new ArrayList<Long>();
        for (Song song : songs) {
            if (!isChineseOrEnglishName(song.getName())) {
                ids.add(song.getId());
            }
        }
        if (dryRun || ids.isEmpty()) {
            return Result.ok(ids.size());
        }
        return Result.ok(mapper.deleteBatchIds(ids));
    }

    private boolean isChineseOrEnglishName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        for (int index = 0; index < name.length(); ) {
            int codePoint = name.codePointAt(index);
            if (!isAllowedNameChar(codePoint)) {
                return false;
            }
            index += Character.charCount(codePoint);
        }
        return true;
    }

    private boolean isAllowedNameChar(int codePoint) {
        // ASCII 可见字符（英文、数字、英文标点）
        if (codePoint >= 0x20 && codePoint <= 0x7E) {
            return true;
        }
        // 空白字符
        if (Character.isWhitespace(codePoint)) {
            return true;
        }
        // 汉字（含扩展区）
        if (Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN) {
            return true;
        }
        // 常用中文标点
        return CHINESE_PUNCTUATIONS.indexOf(codePoint) >= 0;
    }
}
