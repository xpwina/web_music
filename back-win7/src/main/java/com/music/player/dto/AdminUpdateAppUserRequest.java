package com.music.player.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AdminUpdateAppUserRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称不能超过50个字符")
    private String nickname;

    private Integer sex;

    @Size(max = 255, message = "个性签名不能超过255个字符")
    private String signature;

    private Integer status;
}
