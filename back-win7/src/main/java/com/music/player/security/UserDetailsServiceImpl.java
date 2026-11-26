package com.music.player.security;

import com.music.player.entity.AppUser;
import com.music.player.service.AppUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final String DEFAULT_ROLE = "ROLE_USER";

    private final AppUserService appUserService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser appUser = appUserService.getByUsername(username);
        if (appUser == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return User.withUsername(appUser.getUsername())
                .password(appUser.getPassword())
                .authorities(DEFAULT_ROLE)
                .disabled(!Integer.valueOf(1).equals(appUser.getStatus()))
                .build();
    }
}
