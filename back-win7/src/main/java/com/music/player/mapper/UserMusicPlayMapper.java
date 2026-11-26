package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.entity.Song;
import com.music.player.entity.UserMusicPlay;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMusicPlayMapper extends BaseMapper<UserMusicPlay> {

    @Select("SELECT s.* FROM user_music_play p "
            + "JOIN song s ON s.id = p.song_id "
            + "WHERE p.user_id = #{userId} AND s.status = 1 "
            + "ORDER BY p.update_time DESC, p.id DESC")
    Page<Song> selectRecentSongs(Page<Song> page, @Param("userId") Long userId);

    @Insert("INSERT INTO user_music_play (user_id, song_id) VALUES (#{userId}, #{songId}) "
            + "ON DUPLICATE KEY UPDATE update_time = CURRENT_TIMESTAMP")
    int touch(@Param("userId") Long userId, @Param("songId") Long songId);

    @Select("SELECT COUNT(*) FROM user_music_play p JOIN song s ON s.id = p.song_id "
            + "WHERE p.user_id = #{userId} AND s.status = 1")
    long countRecentSongs(@Param("userId") Long userId);
}
