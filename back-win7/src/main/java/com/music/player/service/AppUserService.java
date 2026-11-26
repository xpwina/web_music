package com.music.player.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.music.player.entity.AppUser;

public interface AppUserService extends IService<AppUser> {

    AppUser getByUsername(String username);

    AppUser getByNickname(String nickname);
}
