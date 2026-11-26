package com.music.player.dto;

import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * 通用分页响应。
 */
@Data
public class PageResponse<T> {

    private long page;

    private int size;

    private long total;

    private long pages;

    private List<T> records;

    public static <T> PageResponse<T> of(long page, long size, long total, List<T> records) {
        PageResponse<T> response = new PageResponse<T>();
        response.setPage(page);
        response.setSize((int) size);
        response.setTotal(total);
        response.setPages(size <= 0 ? 0 : (total + size - 1) / size);
        response.setRecords(records == null ? Collections.<T>emptyList() : records);
        return response;
    }
}
