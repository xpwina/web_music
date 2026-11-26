package com.music.player.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.entity.AppUser;
import com.music.player.entity.UserFollow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

public interface UserFollowMapper extends BaseMapper<UserFollow> {

    @Select("SELECT COUNT(*) FROM user_follow WHERE user_id = #{userId} AND follow_user_id = #{followUserId}")
    int countByUserAndTarget(@Param("userId") Long userId, @Param("followUserId") Long followUserId);

    @Select("SELECT COUNT(*) FROM user_follow WHERE follow_user_id = #{userId}")
    long countFollowers(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM user_follow WHERE user_id = #{userId}")
    long countFollowing(@Param("userId") Long userId);

    @Select("SELECT u.* FROM user_follow f JOIN app_user u ON u.id = f.follow_user_id "
            + "WHERE f.user_id = #{userId} AND u.status = 1 "
            + "ORDER BY f.create_time DESC, f.id DESC")
    Page<AppUser> selectFollowingUsers(Page<AppUser> page, @Param("userId") Long userId);

    @Select("SELECT u.* FROM user_follow f JOIN app_user u ON u.id = f.user_id "
            + "WHERE f.follow_user_id = #{userId} AND u.status = 1 "
            + "ORDER BY f.create_time DESC, f.id DESC")
    Page<AppUser> selectFollowerUsers(Page<AppUser> page, @Param("userId") Long userId);

    @Select("<script>SELECT follow_user_id FROM user_follow WHERE user_id = #{userId} "
            + "AND follow_user_id IN "
            + "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    List<Long> selectFollowingIds(@Param("userId") Long userId,
                                  @Param("userIds") Collection<Long> userIds);
}
