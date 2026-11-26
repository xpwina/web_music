package com.music.player.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("app_user")
public class AppUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String nickname;

    private String username;

    @JsonIgnore
    private String password;

    private String avatar;

    private Integer sex;

    private String signature;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
