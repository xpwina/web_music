package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("song_type")
public class SongType extends BaseEntity {

    @NotBlank(message = "类型名称不能为空")
    private String name;

    private Integer status;
}
