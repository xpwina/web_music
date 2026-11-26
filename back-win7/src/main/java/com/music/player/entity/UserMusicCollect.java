package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_music_collect")
public class UserMusicCollect extends BaseEntity {

    private Long userId;

    private Long songId;
}
