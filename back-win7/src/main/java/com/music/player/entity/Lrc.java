package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("lrc")
public class Lrc extends BaseEntity {

    @NotBlank(message = "歌词路径不能为空")
    private String path;

    private Integer status;
}
