package com.aio.downloader.controller;

import com.aio.downloader.model.MediaInfo;
import com.aio.downloader.model.dto.InfoRequest;
import com.aio.downloader.service.PlatformDetector;
import com.aio.downloader.service.YtDlpService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Resolves metadata for a pasted URL: title, thumbnail, duration and the
 * formats offered in the quality picker. Supports single videos and playlists.
 */
@RestController
@RequestMapping("/api")
public class InfoController {

    private final YtDlpService ytDlp;
    private final PlatformDetector detector;

    public InfoController(YtDlpService ytDlp, PlatformDetector detector) {
        this.ytDlp = ytDlp;
        this.detector = detector;
    }

    @PostMapping("/info")
    public MediaInfo info(@Valid @RequestBody InfoRequest request) {
        String url = request.url().trim();
        String platform = detector.requireSupported(url);
        return ytDlp.fetchInfo(url, platform);
    }
}
