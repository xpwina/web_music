package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.music.player.entity.Song;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SongMapper extends BaseMapper<Song> {

    @Update("UPDATE song SET play_count = COALESCE(play_count, 0) + 1 "
            + "WHERE id = #{id} AND status = 1")
    int incrementPlayCount(@Param("id") Long id);

    @Update("UPDATE song SET collect_count = COALESCE(collect_count, 0) + 1 WHERE id = #{id}")
    int incrementCollectCount(@Param("id") Long id);

    @Update("UPDATE song SET collect_count = GREATEST(COALESCE(collect_count, 0) - 1, 0) WHERE id = #{id}")
    int decrementCollectCount(@Param("id") Long id);
}
