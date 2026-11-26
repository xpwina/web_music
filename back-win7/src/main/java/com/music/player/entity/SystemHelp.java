package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_help")
public class SystemHelp extends BaseEntity {

    @NotBlank(message = "帮助内容不能为空")
    private String content;

    private Integer status;
}
