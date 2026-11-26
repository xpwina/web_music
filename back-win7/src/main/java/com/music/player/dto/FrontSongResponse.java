package com.music.player.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台歌曲信息，不暴露音频真实地址。
 */
@Data
public class FrontSongResponse {

    private Long id;

    private String name;

    private String author;

    private Long lrcId;

    /**
     * 仅详情接口返回，列表接口不输出该字段。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String lyrics;

    /**
     * 当前登录用户是否已收藏，未登录时为 false。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean isCollected;

    private Long playCount;

    private Integer collectCount;

    private Long typeId;

    private String typeName;

    private String photo;

    private Integer isPrefer;

    private Integer isHot;

    private Integer canDownload;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    private String playUrl;
}
