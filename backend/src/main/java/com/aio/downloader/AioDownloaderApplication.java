package com.aio.downloader;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the AIO Downloader backend.
 *
 * <p>The app is a small REST API in front of the {@code yt-dlp} CLI:
 * the Vue frontend asks for media info, starts download jobs and follows
 * their progress over Server-Sent Events. Scheduling is enabled for the
 * periodic temp-file cleanup in {@link com.aio.downloader.service.JobService}.
 */
@SpringBootApplication
@EnableScheduling
public class AioDownloaderApplication {

    public static void main(String[] args) {
        SpringApplication.run(AioDownloaderApplication.class, args);
    }
}
