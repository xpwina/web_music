package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 热搜关键词。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("hot_search")
public class HotSearch extends BaseEntity {

    @NotBlank(message = "搜索关键词不能为空")
    @Size(max = 100, message = "搜索关键词不能超过100个字符")
    private String keyword;

    /**
     * 类型：0 普通，1 推荐
     */
    private Integer type;

    private Integer sort;

    private Integer status;
}
