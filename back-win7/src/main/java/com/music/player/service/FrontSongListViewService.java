package com.music.player.service;

import com.music.player.dto.FrontSongListResponse;
import com.music.player.dto.FrontUserSummary;
import com.music.player.dto.SiteSettings;
import com.music.player.dto.SongListPlayCount;
import com.music.player.dto.SongListSongCount;
import com.music.player.entity.AppUser;
import com.music.player.entity.SongList;
import com.music.player.mapper.PlayListSongMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 前台歌单视图组装：批量加载歌单所属用户详情，并统计歌单内全部歌曲的总播放量。
 */
@Service
public class FrontSongListViewService {

    private final AppUserService appUserService;
    private final PlayListSongMapper playListSongMapper;
    private final SiteSettingsService siteSettingsService;

    public FrontSongListViewService(AppUserService appUserService,
                                    PlayListSongMapper playListSongMapper,
                                    SiteSettingsService siteSettingsService) {
        this.appUserService = appUserService;
        this.playListSongMapper = playListSongMapper;
        this.siteSettingsService = siteSettingsService;
    }

    public List<FrontSongListResponse> toResponses(List<SongList> songLists) {
        if (songLists == null || songLists.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> userIds = songLists.stream()
                .map(SongList::getUserId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        Map<Long, AppUser> userMap = userIds.isEmpty()
                ? Collections.<Long, AppUser>emptyMap()
                : appUserService.listByIds(userIds).stream()
                        .collect(Collectors.toMap(AppUser::getId, Function.identity()));

        Set<Long> songListIds = songLists.stream()
                .map(SongList::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Long> totalPlayCountMap = songListIds.isEmpty()
                ? Collections.<Long, Long>emptyMap()
                : playListSongMapper.selectTotalPlayCounts(songListIds).stream()
                        .filter(item -> item.getSongListId() != null)
                        .collect(Collectors.toMap(SongListPlayCount::getSongListId,
                                SongListPlayCount::getTotalPlayCount));
        Map<Long, Integer> songCountMap = songListIds.isEmpty()
                ? Collections.<Long, Integer>emptyMap()
                : playListSongMapper.selectSongCounts(songListIds).stream()
                        .filter(item -> item.getSongListId() != null)
                        .collect(Collectors.toMap(SongListSongCount::getSongListId,
                                SongListSongCount::getSongCount));

        SiteSettings settings = siteSettingsService.get();
        String defaultSongListCover = settings.getDefaultSongListCover();
        String defaultUserAvatar = settings.getDefaultUserAvatar();

        return songLists.stream().map(songList -> {
            FrontSongListResponse response = new FrontSongListResponse();
            BeanUtils.copyProperties(songList, response);
            response.setTotalPlayCount(totalPlayCountMap.getOrDefault(songList.getId(), 0L));
            response.setSongCount(songCountMap.getOrDefault(songList.getId(), 0));
            if (!StringUtils.hasText(response.getPhoto()) && StringUtils.hasText(defaultSongListCover)) {
                response.setPhoto(defaultSongListCover);
            }
            AppUser user = Objects.isNull(songList.getUserId()) ? null : userMap.get(songList.getUserId());
            if (user != null) {
                String avatar = StringUtils.hasText(user.getAvatar()) ? user.getAvatar() : defaultUserAvatar;
                response.setUser(new FrontUserSummary(
                        user.getId(), user.getUsername(), user.getNickname(), avatar));
            }
            return response;
        }).collect(Collectors.toList());
    }
}
