package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.dto.FrontUserDetailResponse;
import com.music.player.dto.SiteSettings;
import com.music.player.entity.AppUser;
import com.music.player.entity.SongList;
import com.music.player.mapper.SongListCollectMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.mapper.UserFollowMapper;
import com.music.player.mapper.UserMusicCollectMapper;
import com.music.player.mapper.UserMusicPlayMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 前台用户详情组装。
 */
@Service
public class FrontUserDetailService {

    private final SiteSettingsService siteSettingsService;
    private final SongListMapper songListMapper;
    private final SongListCollectMapper songListCollectMapper;
    private final UserFollowMapper userFollowMapper;
    private final UserMusicCollectMapper userMusicCollectMapper;
    private final UserMusicPlayMapper userMusicPlayMapper;

    public FrontUserDetailService(SiteSettingsService siteSettingsService,
                                  SongListMapper songListMapper,
                                  SongListCollectMapper songListCollectMapper,
                                  UserFollowMapper userFollowMapper,
                                  UserMusicCollectMapper userMusicCollectMapper,
                                  UserMusicPlayMapper userMusicPlayMapper) {
        this.siteSettingsService = siteSettingsService;
        this.songListMapper = songListMapper;
        this.songListCollectMapper = songListCollectMapper;
        this.userFollowMapper = userFollowMapper;
        this.userMusicCollectMapper = userMusicCollectMapper;
        this.userMusicPlayMapper = userMusicPlayMapper;
    }

    /**
     * @param user    要展示的用户
     * @param current 当前登录用户，未登录传 null
     */
    public FrontUserDetailResponse build(AppUser user, AppUser current) {
        SiteSettings settings = siteSettingsService.get();
        FrontUserDetailResponse response = new FrontUserDetailResponse();
        response.setId(user.getId());
        response.setNickname(user.getNickname());
        response.setAvatar(StringUtils.hasText(user.getAvatar())
                ? user.getAvatar() : settings.getDefaultUserAvatar());
        response.setSex(user.getSex() == null ? 0 : user.getSex());
        response.setSignature(user.getSignature());

        Long userId = user.getId();
        boolean self = current != null && current.getId().equals(userId);

        response.setFollowerCount(userFollowMapper.countFollowers(userId));
        response.setFollowingCount(userFollowMapper.countFollowing(userId));
        response.setCollectedSongCount((long) userMusicCollectMapper.countByUser(userId));
        response.setRecentPlayCount(userMusicPlayMapper.countRecentSongs(userId));
        response.setCollectedSongListCount(songListCollectMapper.countCollectedSongLists(userId));

        // 本人查看时统计全部歌单，其他人查看时只统计公开歌单
        QueryWrapper<SongList> songListQuery = new QueryWrapper<SongList>()
                .eq("user_id", userId)
                .eq("status", 1);
        if (!self) {
            songListQuery.eq("is_private", 0);
        }
        response.setSongListCount(songListMapper.selectCount(songListQuery));

        response.setIsSelf(self);
        response.setIsFollowing(current != null && !self
                && userFollowMapper.countByUserAndTarget(current.getId(), userId) > 0);
        return response;
    }
}
