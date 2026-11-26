package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.music.player.entity.SongList;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SongListMapper extends BaseMapper<SongList> {

    @Update("UPDATE song_list SET collect_count = COALESCE(collect_count, 0) + 1 WHERE id = #{id}")
    int incrementCollectCount(@Param("id") Long id);

    @Update("UPDATE song_list SET collect_count = GREATEST(COALESCE(collect_count, 0) - 1, 0) WHERE id = #{id}")
    int decrementCollectCount(@Param("id") Long id);
}
