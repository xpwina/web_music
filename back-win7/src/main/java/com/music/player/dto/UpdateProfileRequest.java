package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;

/**
 * 修改当前用户资料请求，字段为空表示不修改。
 */
@Data
public class UpdateProfileRequest {

    @Size(max = 50, message = "昵称不能超过50个字符")
    private String nickname;

    @Size(max = 500, message = "头像地址不能超过500个字符")
    private String avatar;

    /**
     * 0 保密 1 男 2 女
     */
    @Min(value = 0, message = "性别不合法")
    @Max(value = 2, message = "性别不合法")
    private Integer sex;

    @Size(max = 255, message = "个性签名不能超过255个字符")
    private String signature;
}
