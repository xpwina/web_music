package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.entity.SongList;
import com.music.player.entity.SongListCollect;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SongListCollectMapper extends BaseMapper<SongListCollect> {

    @Select("SELECT COUNT(*) FROM song_list_collect WHERE user_id = #{userId} AND song_list_id = #{songListId}")
    int countByUserAndList(@Param("userId") Long userId, @Param("songListId") Long songListId);

    @Select("SELECT sl.* FROM song_list_collect c JOIN song_list sl ON sl.id = c.song_list_id "
            + "WHERE c.user_id = #{userId} AND sl.status = 1 AND sl.is_private = 0 "
            + "ORDER BY c.create_time DESC, c.id DESC")
    Page<SongList> selectCollectedSongLists(Page<SongList> page, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM song_list_collect c JOIN song_list sl ON sl.id = c.song_list_id "
            + "WHERE c.user_id = #{userId} AND sl.status = 1 AND sl.is_private = 0")
    long countCollectedSongLists(@Param("userId") Long userId);
}
