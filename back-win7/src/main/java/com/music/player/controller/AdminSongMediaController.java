package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.ArtistFetchResult;
import com.music.player.dto.CoverFetchResult;
import com.music.player.dto.LyricsFetchResult;
import com.music.player.entity.Song;
import com.music.player.service.ArtistService;
import com.music.player.service.CoverService;
import com.music.player.service.LyricsService;
import com.music.player.service.SongUploadService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 后台歌曲媒体资源抓取接口。
 */
@RestController
@RequestMapping("/api/admin/songs")
public class AdminSongMediaController {

    private final LyricsService lyricsService;
    private final CoverService coverService;
    private final ArtistService artistService;
    private final SongUploadService songUploadService;

    public AdminSongMediaController(LyricsService lyricsService,
                                    CoverService coverService,
                                    ArtistService artistService,
                                    SongUploadService songUploadService) {
        this.lyricsService = lyricsService;
        this.coverService = coverService;
        this.artistService = artistService;
        this.songUploadService = songUploadService;
    }

    @PostMapping("/upload")
    public Result<Song> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(songUploadService.upload(file));
    }

    @PostMapping("/{id}/fetch-artist")
    public Result<ArtistFetchResult> fetchArtist(@PathVariable Long id) {
        return Result.ok(artistService.fetch(id));
    }

    @PostMapping("/{id}/fetch-lyrics")
    public Result<LyricsFetchResult> fetchLyrics(@PathVariable Long id) {
        return Result.ok(lyricsService.fetch(id));
    }

    @PostMapping("/{id}/fetch-cover")
    public Result<CoverFetchResult> fetchCover(@PathVariable Long id) {
        return Result.ok(coverService.fetch(id));
    }
}
