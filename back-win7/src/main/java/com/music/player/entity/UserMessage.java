package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_message")
public class UserMessage extends BaseEntity {

    private Long userId;

    /**
     * 1 关注 2 取消关注 3 歌单推荐 4 歌单热门
     */
    private Integer type;

    private String title;

    private String content;

    /**
     * 0 未读 1 已读
     */
    private Integer isRead;
}
