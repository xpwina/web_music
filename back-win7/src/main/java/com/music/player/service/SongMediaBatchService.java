package com.music.player.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.music.player.dto.SongMediaBatchStatus;
import com.music.player.entity.Song;
import com.music.player.mapper.SongMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * 批量补全缺失的歌词和封面，任务在后台线程执行，并提供进度查询。
 */
@Service
public class SongMediaBatchService {

    private static final Logger log = LoggerFactory.getLogger(SongMediaBatchService.class);

    private final SongMapper songMapper;
    private final LyricsService lyricsService;
    private final CoverService coverService;
    private final Executor executor;

    private final TaskState lyricsState = new TaskState();
    private final TaskState coverState = new TaskState();

    public SongMediaBatchService(SongMapper songMapper,
                                 LyricsService lyricsService,
                                 CoverService coverService,
                                 @Qualifier("songBatchExecutor") Executor executor) {
        this.songMapper = songMapper;
        this.lyricsService = lyricsService;
        this.coverService = coverService;
        this.executor = executor;
    }

    public synchronized SongMediaBatchStatus startLyricsFetch() {
        if (lyricsState.isRunning()) {
            return lyricsState.snapshot();
        }
        List<Long> ids = new ArrayList<Long>();
        for (Song song : songMapper.selectList(new QueryWrapper<Song>().isNull("lrc_id"))) {
            ids.add(song.getId());
        }
        lyricsState.start(ids.size());
        if (!ids.isEmpty()) {
            executor.execute(() -> runLyrics(ids));
        }
        return lyricsState.snapshot();
    }

    public synchronized SongMediaBatchStatus startCoverFetch() {
        if (coverState.isRunning()) {
            return coverState.snapshot();
        }
        QueryWrapper<Song> wrapper = new QueryWrapper<Song>()
                .and(w -> w.isNull("photo").or().eq("photo", ""));
        List<Long> ids = new ArrayList<Long>();
        for (Song song : songMapper.selectList(wrapper)) {
            ids.add(song.getId());
        }
        coverState.start(ids.size());
        if (!ids.isEmpty()) {
            executor.execute(() -> runCovers(ids));
        }
        return coverState.snapshot();
    }

    public SongMediaBatchStatus lyricsStatus() {
        return lyricsState.snapshot();
    }

    public SongMediaBatchStatus coverStatus() {
        return coverState.snapshot();
    }

    private void runLyrics(List<Long> ids) {
        log.info("开始批量获取歌词，共 {} 首", ids.size());
        try {
            for (Long id : ids) {
                try {
                    lyricsService.fetch(id);
                    lyricsState.success();
                } catch (Exception ex) {
                    lyricsState.fail();
                    log.info("批量获取歌词失败，歌曲 {}: {}", id, ex.getMessage());
                }
            }
        } finally {
            lyricsState.finish();
            SongMediaBatchStatus status = lyricsState.snapshot();
            log.info("批量获取歌词完成，成功 {} 首，失败 {} 首", status.getSuccess(), status.getFailed());
        }
    }

    private void runCovers(List<Long> ids) {
        log.info("开始批量获取封面，共 {} 首", ids.size());
        try {
            for (Long id : ids) {
                try {
                    coverService.fetch(id);
                    coverState.success();
                } catch (Exception ex) {
                    coverState.fail();
                    log.info("批量获取封面失败，歌曲 {}: {}", id, ex.getMessage());
                }
            }
        } finally {
            coverState.finish();
            SongMediaBatchStatus status = coverState.snapshot();
            log.info("批量获取封面完成，成功 {} 首，失败 {} 首", status.getSuccess(), status.getFailed());
        }
    }

    /**
     * 单个批次任务的状态，固定在单线程中执行，仅需保证读写可见性。
     */
    private static class TaskState {

        private boolean running;
        private int total;
        private int processed;
        private int success;
        private int failed;

        synchronized void start(int total) {
            this.total = total;
            this.processed = 0;
            this.success = 0;
            this.failed = 0;
            this.running = total > 0;
        }

        synchronized void success() {
            processed++;
            success++;
        }

        synchronized void fail() {
            processed++;
            failed++;
        }

        synchronized void finish() {
            running = false;
        }

        synchronized boolean isRunning() {
            return running;
        }

        synchronized SongMediaBatchStatus snapshot() {
            SongMediaBatchStatus status = new SongMediaBatchStatus();
            status.setRunning(running);
            status.setTotal(total);
            status.setProcessed(processed);
            status.setSuccess(success);
            status.setFailed(failed);
            return status;
        }
    }
}
