package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.entity.Song;
import com.music.player.entity.UserMusicCollect;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMusicCollectMapper extends BaseMapper<UserMusicCollect> {

    @Select("SELECT s.* FROM user_music_collect c "
            + "JOIN song s ON s.id = c.song_id "
            + "WHERE c.user_id = #{userId} AND s.status = 1 "
            + "ORDER BY c.create_time DESC, c.id DESC")
    Page<Song> selectCollectedSongs(Page<Song> page, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM user_music_collect WHERE user_id = #{userId} AND song_id = #{songId}")
    int countByUserAndSong(@Param("userId") Long userId, @Param("songId") Long songId);

    @Select("SELECT COUNT(*) FROM user_music_collect c JOIN song s ON s.id = c.song_id "
            + "WHERE c.user_id = #{userId} AND s.status = 1")
    int countByUser(@Param("userId") Long userId);
}
