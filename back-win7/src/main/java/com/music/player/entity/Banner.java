package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("banner")
public class Banner extends BaseEntity {

    @NotBlank(message = "轮播图片不能为空")
    private String image;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String link;

    private Integer status;
}
