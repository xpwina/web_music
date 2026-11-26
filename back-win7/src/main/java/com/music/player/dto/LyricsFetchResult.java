package com.music.player.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LyricsFetchResult {

    private String source;

    private String path;

    private Long lrcId;
}
