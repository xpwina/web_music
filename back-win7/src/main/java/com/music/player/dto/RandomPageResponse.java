package com.music.player.dto;

import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * 随机分页响应。seed 用于保证多页请求共享同一条随机序列，避免跨页重复。
 */
@Data
public class RandomPageResponse<T> {

    private Long seed;

    private long page;

    private int size;

    private long total;

    private long pages;

    private List<T> records;

    public static <T> RandomPageResponse<T> of(long seed, long page, int size, long total, List<T> records) {
        RandomPageResponse<T> response = new RandomPageResponse<T>();
        response.setSeed(seed);
        response.setPage(page);
        response.setSize(size);
        response.setTotal(total);
        response.setPages(size <= 0 ? 0 : (total + size - 1) / size);
        response.setRecords(records == null ? Collections.<T>emptyList() : records);
        return response;
    }
}
