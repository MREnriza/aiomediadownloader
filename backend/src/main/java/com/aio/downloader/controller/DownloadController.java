package com.aio.downloader.controller;

import com.aio.downloader.model.DownloadJob;
import com.aio.downloader.model.JobStatus;
import com.aio.downloader.model.dto.DownloadRequest;
import com.aio.downloader.service.JobService;
import com.aio.downloader.service.PlatformDetector;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Manages download jobs: starting a job, following its progress over SSE,
 * and serving the finished file.
 */
@RestController
@RequestMapping("/api/download")
public class DownloadController {

    private final JobService jobService;
    private final PlatformDetector detector;

    public DownloadController(JobService jobService, PlatformDetector detector) {
        this.jobService = jobService;
        this.detector = detector;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> start(@Valid @RequestBody DownloadRequest request) {
        String url = request.url().trim();
        detector.requireSupported(url);
        DownloadJob job = jobService.create(url, request.formatId());
        if (job.getStatus() == JobStatus.ERROR) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", job.getErrorMessage()));
        }
        return ResponseEntity.ok(Map.of("jobId", job.getId()));
    }

    @GetMapping("/{id}/progress")
    public SseEmitter progress(@PathVariable String id) {
        SseEmitter emitter = jobService.subscribe(id);
        if (emitter == null) {
            throw new JobNotFoundException(id);
        }
        return emitter;
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable String id) {
        DownloadJob job = jobService.get(id).orElseThrow(() -> new JobNotFoundException(id));
        if (job.getStatus() != JobStatus.DONE || job.getFilePath() == null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        String fileName = job.getFileName() == null ? "download" : job.getFileName();
        String encoded = java.net.URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(job.getFilePath()));
    }

    /** Returned when a job id is unknown or has already been cleaned up. */
    public static class JobNotFoundException extends RuntimeException {
        public JobNotFoundException(String id) {
            super("Unknown job: " + id);
        }
    }
}
