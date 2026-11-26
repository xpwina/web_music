package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.Size;

/**
 * 关于页面内容，主要功能按行分隔。
 */
@Data
public class AboutContent {

    @Size(max = 50, message = "版本号不能超过50个字符")
    private String version;

    @Size(max = 1000, message = "应用介绍不能超过1000个字符")
    private String intro;

    @Size(max = 2000, message = "主要功能不能超过2000个字符")
    private String features;

    @Size(max = 500, message = "联系信息不能超过500个字符")
    private String contact;

    @Size(max = 255, message = "版权信息不能超过255个字符")
    private String copyright;
}
