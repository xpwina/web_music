package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.dto.DashboardStats;
import com.music.player.entity.AppUser;
import com.music.player.entity.Song;
import com.music.player.entity.SongList;
import com.music.player.entity.SongType;
import com.music.player.entity.UserFeedback;
import com.music.player.entity.UserMusicPlay;
import com.music.player.mapper.AppUserMapper;
import com.music.player.mapper.SongListMapper;
import com.music.player.mapper.SongMapper;
import com.music.player.mapper.SongTypeMapper;
import com.music.player.mapper.UserFeedbackMapper;
import com.music.player.mapper.UserMusicPlayMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台首页统计数据。
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");
    private static final int WEEK_DAYS = 7;
    private static final int TREND_DAYS = 30;

    private final AppUserMapper appUserMapper;
    private final SongMapper songMapper;
    private final SongListMapper songListMapper;
    private final SongTypeMapper songTypeMapper;
    private final UserFeedbackMapper userFeedbackMapper;
    private final UserMusicPlayMapper userMusicPlayMapper;

    public DashboardService(AppUserMapper appUserMapper,
                            SongMapper songMapper,
                            SongListMapper songListMapper,
                            SongTypeMapper songTypeMapper,
                            UserFeedbackMapper userFeedbackMapper,
                            UserMusicPlayMapper userMusicPlayMapper) {
        this.appUserMapper = appUserMapper;
        this.songMapper = songMapper;
        this.songListMapper = songListMapper;
        this.songTypeMapper = songTypeMapper;
        this.userFeedbackMapper = userFeedbackMapper;
        this.userMusicPlayMapper = userMusicPlayMapper;
    }

    public DashboardStats getStats() {
        DashboardStats stats = new DashboardStats();
        stats.setUserCount(appUserMapper.selectCount(null));
        stats.setSongCount(songMapper.selectCount(null));
        stats.setSongListCount(songListMapper.selectCount(null));
        stats.setPendingFeedbackCount(userFeedbackMapper.selectCount(
                new QueryWrapper<UserFeedback>().eq("status", 0)));
        stats.setSongTypeDistribution(buildSongTypeDistribution());
        stats.setWeeklyPlays(buildWeeklyPlays());
        stats.setTrend(buildTrend());
        return stats;
    }

    private List<DashboardStats.NameValue> buildSongTypeDistribution() {
        List<SongType> types = songTypeMapper.selectList(new QueryWrapper<SongType>().orderByAsc("id"));
        List<DashboardStats.NameValue> result = new ArrayList<>();
        for (SongType type : types) {
            long total = songMapper.selectCount(new QueryWrapper<Song>().eq("type_id", type.getId()));
            if (total > 0) {
                result.add(new DashboardStats.NameValue(type.getName(), total));
            }
        }
        long unclassified = songMapper.selectCount(new QueryWrapper<Song>().isNull("type_id"));
        if (unclassified > 0) {
            result.add(new DashboardStats.NameValue("未分类", unclassified));
        }
        result.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        return result;
    }

    private List<DashboardStats.NameValue> buildWeeklyPlays() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(WEEK_DAYS - 1);
        Map<LocalDate, Long> counts = countPlaysByDay(start.atStartOfDay());
        List<DashboardStats.NameValue> result = new ArrayList<>();
        for (int i = WEEK_DAYS - 1; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            result.add(new DashboardStats.NameValue(day.format(DAY_FORMAT),
                    counts.getOrDefault(day, 0L)));
        }
        return result;
    }

    private List<DashboardStats.TrendPoint> buildTrend() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1);
        LocalDateTime startTime = start.atStartOfDay();

        Map<LocalDate, Long> newUsers = countByDay(appUserMapper.selectMaps(new QueryWrapper<AppUser>()
                .select("DATE(create_time) AS day", "COUNT(*) AS total")
                .ge("create_time", startTime)
                .groupBy("DATE(create_time)")));
        Map<LocalDate, Long> plays = countPlaysByDay(startTime);

        List<DashboardStats.TrendPoint> result = new ArrayList<>();
        for (int i = TREND_DAYS - 1; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            result.add(new DashboardStats.TrendPoint(day.format(DAY_FORMAT),
                    newUsers.getOrDefault(day, 0L),
                    plays.getOrDefault(day, 0L)));
        }
        return result;
    }

    private Map<LocalDate, Long> countPlaysByDay(LocalDateTime startTime) {
        return countByDay(userMusicPlayMapper.selectMaps(new QueryWrapper<UserMusicPlay>()
                .select("DATE(update_time) AS day", "COUNT(*) AS total")
                .ge("update_time", startTime)
                .groupBy("DATE(update_time)")));
    }

    private Map<LocalDate, Long> countByDay(List<Map<String, Object>> rows) {
        Map<LocalDate, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            LocalDate day = toLocalDate(valueOf(row, "day"));
            Object total = valueOf(row, "total");
            if (day != null && total instanceof Number) {
                result.put(day, ((Number) total).longValue());
            }
        }
        return result;
    }

    private Object valueOf(Map<String, Object> row, String key) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof java.sql.Date) {
            return ((java.sql.Date) value).toLocalDate();
        }
        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).toLocalDate();
        }
        if (value instanceof java.util.Date) {
            return ((java.util.Date) value).toInstant()
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate();
        }
        if (value != null) {
            return LocalDate.parse(String.valueOf(value));
        }
        return null;
    }
}
