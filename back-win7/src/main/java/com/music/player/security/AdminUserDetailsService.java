package com.music.player.security;

import com.music.player.entity.AdminUser;
import com.music.player.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminUserDetailsService {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private final AdminUserService adminUserService;

    public UserDetails loadUserByUsername(String username) {
        AdminUser adminUser = adminUserService.getByUsername(username);
        if (adminUser == null) {
            throw new UsernameNotFoundException("管理员不存在");
        }
        return User.withUsername(adminUser.getUsername())
                .password(adminUser.getPassword())
                .authorities(ADMIN_AUTHORITY)
                .disabled(!Integer.valueOf(1).equals(adminUser.getStatus()))
                .build();
    }
}
