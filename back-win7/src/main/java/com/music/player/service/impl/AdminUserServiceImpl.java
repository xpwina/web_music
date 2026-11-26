package com.music.player.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.music.player.entity.AdminUser;
import com.music.player.mapper.AdminUserMapper;
import com.music.player.service.AdminUserService;
import org.springframework.stereotype.Service;

@Service
public class AdminUserServiceImpl extends ServiceImpl<AdminUserMapper, AdminUser> implements AdminUserService {

    @Override
    public AdminUser getByUsername(String username) {
        return getOne(Wrappers.<AdminUser>lambdaQuery().eq(AdminUser::getUsername, username), false);
    }
}
