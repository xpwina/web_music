package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.dto.SongListPlayCount;
import com.music.player.dto.SongListSongCount;
import com.music.player.entity.PlayListSong;
import com.music.player.entity.Song;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

public interface PlayListSongMapper extends BaseMapper<PlayListSong> {

    @Select("SELECT s.* FROM play_list_song ps "
            + "JOIN song s ON s.id = ps.song_id "
            + "WHERE ps.song_list_id = #{songListId} AND s.status = 1 "
            + "ORDER BY ps.sort ASC, ps.id ASC")
    Page<Song> selectSongsBySongListId(Page<Song> page, @Param("songListId") Long songListId);

    @Select("SELECT COALESCE(MAX(sort), 0) FROM play_list_song WHERE song_list_id = #{songListId}")
    Integer selectMaxSort(@Param("songListId") Long songListId);

    @Select("SELECT s.* FROM play_list_song ps "
            + "JOIN song s ON s.id = ps.song_id "
            + "WHERE ps.song_list_id = #{songListId} "
            + "ORDER BY ps.sort ASC, ps.id ASC")
    List<Song> selectAllSongsBySongListId(@Param("songListId") Long songListId);

    @Select("<script>SELECT ps.song_list_id AS songListId, COALESCE(SUM(s.play_count), 0) AS totalPlayCount "
            + "FROM play_list_song ps JOIN song s ON s.id = ps.song_id "
            + "WHERE s.status = 1 AND ps.song_list_id IN "
            + "<foreach collection='songListIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY ps.song_list_id</script>")
    List<SongListPlayCount> selectTotalPlayCounts(@Param("songListIds") Collection<Long> songListIds);

    @Select("<script>SELECT ps.song_list_id AS songListId, COUNT(*) AS songCount "
            + "FROM play_list_song ps JOIN song s ON s.id = ps.song_id "
            + "WHERE s.status = 1 AND ps.song_list_id IN "
            + "<foreach collection='songListIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY ps.song_list_id</script>")
    List<SongListSongCount> selectSongCounts(@Param("songListIds") Collection<Long> songListIds);
}
