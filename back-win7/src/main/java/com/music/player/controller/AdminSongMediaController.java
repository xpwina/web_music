package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.ArtistFetchResult;
import com.music.player.dto.CoverFetchResult;
import com.music.player.dto.LyricsFetchResult;
import com.music.player.dto.SongMediaBatchStatus;
import com.music.player.entity.Song;
import com.music.player.service.ArtistService;
import com.music.player.service.CoverService;
import com.music.player.service.LyricsService;
import com.music.player.service.SongMediaBatchService;
import com.music.player.service.SongUploadService;
import org.springframework.web.bind.annotation.GetMapping;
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
    private final SongMediaBatchService songMediaBatchService;

    public AdminSongMediaController(LyricsService lyricsService,
                                    CoverService coverService,
                                    ArtistService artistService,
                                    SongUploadService songUploadService,
                                    SongMediaBatchService songMediaBatchService) {
        this.lyricsService = lyricsService;
        this.coverService = coverService;
        this.artistService = artistService;
        this.songUploadService = songUploadService;
        this.songMediaBatchService = songMediaBatchService;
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

    /**
     * 一键获取所有缺少歌词的歌曲，任务在后台执行。
     */
    @PostMapping("/fetch-missing-lyrics")
    public Result<SongMediaBatchStatus> fetchMissingLyrics() {
        return Result.ok(songMediaBatchService.startLyricsFetch());
    }

    @GetMapping("/fetch-missing-lyrics/status")
    public Result<SongMediaBatchStatus> fetchMissingLyricsStatus() {
        return Result.ok(songMediaBatchService.lyricsStatus());
    }

    /**
     * 一键获取所有缺少封面的歌曲，任务在后台执行。
     */
    @PostMapping("/fetch-missing-covers")
    public Result<SongMediaBatchStatus> fetchMissingCovers() {
        return Result.ok(songMediaBatchService.startCoverFetch());
    }

    @GetMapping("/fetch-missing-covers/status")
    public Result<SongMediaBatchStatus> fetchMissingCoversStatus() {
        return Result.ok(songMediaBatchService.coverStatus());
    }
}
