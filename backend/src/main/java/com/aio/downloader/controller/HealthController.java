package com.aio.downloader.controller;

import com.aio.downloader.service.PlatformDetector;
import com.aio.downloader.service.YtDlpService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Reports whether the external tools (yt-dlp, ffmpeg) are reachable and which
 * platforms are supported. The frontend can use it to show setup warnings.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final YtDlpService ytDlp;
    private final PlatformDetector detector;

    public HealthController(YtDlpService ytDlp, PlatformDetector detector) {
        this.ytDlp = ytDlp;
        this.detector = detector;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "ytDlp", ytDlp.ytDlpAvailable(),
                "ffmpeg", ytDlp.ffmpegAvailable(),
                "cookies", ytDlp.cookiesStatus(),
                "platforms", detector.supportedPlatforms());
    }
}
