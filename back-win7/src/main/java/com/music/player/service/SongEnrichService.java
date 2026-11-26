package com.music.player.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 上传后在后台补全歌手、歌词和封面，避免上传请求被外部接口拖慢。
 */
@Service
public class SongEnrichService {

    private static final Logger log = LoggerFactory.getLogger(SongEnrichService.class);

    private final ArtistService artistService;
    private final LyricsService lyricsService;
    private final CoverService coverService;

    public SongEnrichService(ArtistService artistService,
                             LyricsService lyricsService,
                             CoverService coverService) {
        this.artistService = artistService;
        this.lyricsService = lyricsService;
        this.coverService = coverService;
    }

    @Async("songEnrichExecutor")
    public void enrich(Long songId, String originalName, boolean resolveArtist, boolean resolveCover) {
        if (resolveArtist) {
            try {
                artistService.fetch(songId, originalName);
            } catch (Exception ex) {
                log.info("后台补全歌手失败，歌曲 {}: {}", songId, ex.getMessage());
            }
        }
        try {
            lyricsService.fetch(songId);
        } catch (Exception ex) {
            log.info("后台补全歌词失败，歌曲 {}: {}", songId, ex.getMessage());
        }
        if (resolveCover) {
            try {
                coverService.fetch(songId);
            } catch (Exception ex) {
                log.info("后台补全封面失败，歌曲 {}: {}", songId, ex.getMessage());
            }
        }
        log.info("歌曲 {} 后台信息补全完成", songId);
    }
}
