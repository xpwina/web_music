package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("song")
public class Song extends BaseEntity {

    @NotBlank(message = "歌曲名称不能为空")
    private String name;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String author;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long lrcId;

    private Long playCount;

    private Integer collectCount;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long typeId;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String photo;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String link;

    private Integer isPrefer;

    private Integer isHot;

    private Integer canDownload;

    private Integer status;
}
