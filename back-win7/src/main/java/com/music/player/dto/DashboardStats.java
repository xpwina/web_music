package com.music.player.dto;

import lombok.Data;

import java.util.List;

/**
 * 后台首页统计数据。
 */
@Data
public class DashboardStats {

    private long userCount;

    private long songCount;

    private long songListCount;

    private long pendingFeedbackCount;

    /**
     * 歌曲类型分布
     */
    private List<NameValue> songTypeDistribution;

    /**
     * 近7天播放活跃
     */
    private List<NameValue> weeklyPlays;

    /**
     * 近30天新增用户与播放趋势
     */
    private List<TrendPoint> trend;

    @Data
    public static class NameValue {

        private String name;

        private long value;

        public NameValue() {
        }

        public NameValue(String name, long value) {
            this.name = name;
            this.value = value;
        }
    }

    @Data
    public static class TrendPoint {

        private String name;

        private long newUsers;

        private long plays;

        public TrendPoint() {
        }

        public TrendPoint(String name, long newUsers, long plays) {
            this.name = name;
            this.newUsers = newUsers;
            this.plays = plays;
        }
    }
}
