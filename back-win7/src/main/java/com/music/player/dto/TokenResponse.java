package com.music.player.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {

    private String token;

    private String tokenType;

    private long expiresIn;

    private Long userId;

    private String username;

    private String nickname;

    private String role;
}
