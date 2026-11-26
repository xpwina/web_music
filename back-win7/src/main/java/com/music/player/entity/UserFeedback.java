package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_feedback")
public class UserFeedback extends BaseEntity {

    private Long userId;

    private String content;

    private String contact;

    /**
     * 0 待处理 1 已处理
     */
    private Integer status;
}
