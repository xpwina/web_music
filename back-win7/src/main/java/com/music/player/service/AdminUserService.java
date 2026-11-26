package com.music.player.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.music.player.entity.AdminUser;

public interface AdminUserService extends IService<AdminUser> {

    AdminUser getByUsername(String username);
}
