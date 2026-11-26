package com.music.player.dto;

import lombok.Data;

/**
 * 前台热搜关键词。
 */
@Data
public class FrontHotSearchResponse {

    private Long id;

    private String keyword;

    /**
     * 类型：0 普通，1 推荐
     */
    private Integer type;

    private Integer sort;
}
