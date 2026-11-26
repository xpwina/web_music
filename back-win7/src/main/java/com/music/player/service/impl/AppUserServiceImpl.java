package com.music.player.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.music.player.entity.AppUser;
import com.music.player.mapper.AppUserMapper;
import com.music.player.service.AppUserService;
import org.springframework.stereotype.Service;

@Service
public class AppUserServiceImpl extends ServiceImpl<AppUserMapper, AppUser> implements AppUserService {

    @Override
    public AppUser getByUsername(String username) {
        return getOne(Wrappers.<AppUser>lambdaQuery().eq(AppUser::getUsername, username), false);
    }

    @Override
    public AppUser getByNickname(String nickname) {
        return getOne(Wrappers.<AppUser>lambdaQuery().eq(AppUser::getNickname, nickname), false);
    }
}
