package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 用户反馈提交请求。
 */
@Data
public class FeedbackRequest {

    @NotBlank(message = "反馈内容不能为空")
    @Size(max = 1000, message = "反馈内容不能超过1000个字符")
    private String content;

    @Size(max = 100, message = "联系方式不能超过100个字符")
    private String contact;
}
