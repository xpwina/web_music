package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("song_list")
public class SongList extends BaseEntity {

    @NotBlank(message = "歌单名称不能为空")
    private String name;

    private Long userId;

    private Integer collectCount;

    private Long totalPlayCount;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String photo;

    private Integer isPrefer;

    private Integer isHot;

    private Integer isOfficial;

    private Integer isPrivate;

    private Integer status;
}
