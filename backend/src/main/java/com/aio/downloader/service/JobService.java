package com.aio.downloader.service;

import com.aio.downloader.model.DownloadJob;
import com.aio.downloader.model.JobStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Owns download jobs: queueing, progress fan-out to SSE clients, and cleanup.
 */
@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final Map<String, DownloadJob> jobs = new ConcurrentHashMap<>();
    private final ExecutorService executor;
    private final YtDlpService ytDlp;
    private final ObjectMapper mapper;
    private Path downloadRoot;

    @Value("${app.temp-dir:}")
    private String tempDir;

    @Value("${app.job-ttl-minutes:60}")
    private long ttlMinutes;

    public JobService(YtDlpService ytDlp,
                      ObjectMapper mapper,
                      @Value("${app.max-concurrent-jobs:2}") int maxConcurrentJobs) {
        this.ytDlp = ytDlp;
        this.mapper = mapper;
        this.executor = Executors.newFixedThreadPool(maxConcurrentJobs, r -> {
            Thread t = new Thread(r, "download-worker");
            t.setDaemon(true);
            return t;
        });
    }

    @PostConstruct
    void init() throws IOException {
        Path root = (tempDir == null || tempDir.isBlank())
                ? Path.of(System.getProperty("java.io.tmpdir"), "aio-downloader")
                : Path.of(tempDir);
        Files.createDirectories(root);
        this.downloadRoot = root;
        log.info("Download temp directory: {}", root);
    }

    public DownloadJob create(String url, String formatId) {
        DownloadJob job = new DownloadJob(UUID.randomUUID().toString(), url, formatId);
        jobs.put(job.getId(), job);
        try {
            executor.submit(() -> runJob(job));
        } catch (RejectedExecutionException e) {
            job.setStatus(JobStatus.ERROR);
            job.setErrorMessage("Server is busy, try again later");
        }
        return job;
    }

    private void runJob(DownloadJob job) {
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory(downloadRoot, "job-");
            job.setWorkDir(workDir);
            job.setStatus(JobStatus.RUNNING);
            broadcast(job, "progress", snapshot(job));

            List<Path> files = ytDlp.download(job.getUrl(), job.getFormatId(), workDir, (percent, speedBps, etaSeconds) -> {
                job.setPercent(percent);
                job.setSpeedBps(speedBps);
                job.setEtaSeconds(etaSeconds);
                broadcast(job, "progress", snapshot(job));
            });

            // A playlist produces many files; deliver them as a single zip.
            Path result = files.size() == 1 ? files.get(0) : zipFiles(files, workDir.resolve("playlist.zip"));
            job.setFilePath(result);
            job.setFileName(result.getFileName().toString());
            job.setStatus(JobStatus.DONE);
            job.setPercent(100);
            broadcast(job, "done", Map.of(
                    "fileName", job.getFileName(),
                    "fileUrl", "/api/download/" + job.getId() + "/file"));
        } catch (Exception e) {
            log.warn("Download job {} failed: {}", job.getId(), e.getMessage());
            job.setStatus(JobStatus.ERROR);
            job.setErrorMessage(e.getMessage() == null ? "Download failed" : e.getMessage());
            Map<String, Object> payload = new HashMap<>();
            payload.put("message", job.getErrorMessage());
            broadcast(job, "failed", payload);
        } finally {
            completeEmitters(job);
        }
    }

    public Optional<DownloadJob> get(String id) {
        return Optional.ofNullable(jobs.get(id));
    }

    /**
     * Registers an SSE client for a job and sends the current state.
     *
     * @return the emitter, or {@code null} if the job does not exist
     */
    public SseEmitter subscribe(String jobId) {
        DownloadJob job = jobs.get(jobId);
        if (job == null) {
            return null;
        }
        SseEmitter emitter = new SseEmitter(TimeUnit.MINUTES.toMillis(30));
        job.addEmitter(emitter);
        emitter.onCompletion(() -> job.removeEmitter(emitter));
        emitter.onTimeout(() -> {
            job.removeEmitter(emitter);
            emitter.complete();
        });
        emitter.onError(e -> job.removeEmitter(emitter));

        switch (job.getStatus()) {
            case DONE -> sendTo(emitter, "done", Map.of(
                    "fileName", job.getFileName() == null ? "" : job.getFileName(),
                    "fileUrl", "/api/download/" + job.getId() + "/file"));
            case ERROR -> sendTo(emitter, "failed", Map.of(
                    "message", job.getErrorMessage() == null ? "Download failed" : job.getErrorMessage()));
            default -> sendTo(emitter, "progress", snapshot(job));
        }
        if (job.getStatus() == JobStatus.DONE || job.getStatus() == JobStatus.ERROR) {
            emitter.complete();
        }
        return emitter;
    }

    private Map<String, Object> snapshot(DownloadJob job) {
        Map<String, Object> m = new HashMap<>();
        m.put("status", job.getStatus().name());
        m.put("percent", job.getPercent());
        m.put("speedBps", job.getSpeedBps());
        m.put("etaSeconds", job.getEtaSeconds());
        return m;
    }

    private void broadcast(DownloadJob job, String event, Object data) {
        job.touch();
        for (SseEmitter emitter : job.getEmitters()) {
            sendTo(emitter, event, data);
        }
    }

    private void sendTo(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(mapper.writeValueAsString(data)));
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }

    private void completeEmitters(DownloadJob job) {
        for (SseEmitter emitter : job.getEmitters()) {
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // already closed
            }
        }
    }

    /**
     * Deletes finished jobs and their files once the TTL has passed, plus any
     * orphaned directories from crashed runs.
     */
    @Scheduled(fixedDelay = 10 * 60 * 1000)
    public void cleanup() {
        Instant cutoff = Instant.now().minus(ttlMinutes, ChronoUnit.MINUTES);
        jobs.values().removeIf(job -> {
            boolean finished = job.getStatus() == JobStatus.DONE || job.getStatus() == JobStatus.ERROR;
            if (finished && job.getUpdatedAt().isBefore(cutoff)) {
                deleteRecursively(job.getWorkDir());
                return true;
            }
            return false;
        });

        Set<Path> activeDirs = jobs.values().stream()
                .map(DownloadJob::getWorkDir)
                .filter(p -> p != null)
                .collect(Collectors.toSet());
        try (Stream<Path> dirs = Files.list(downloadRoot)) {
            dirs.filter(Files::isDirectory)
                    .filter(d -> !activeDirs.contains(d))
                    .filter(d -> lastModified(d).isBefore(cutoff))
                    .forEach(JobService::deleteRecursively);
        } catch (IOException e) {
            log.debug("Cleanup scan failed: {}", e.getMessage());
        }
    }

    // Package-private for unit tests (see JobServiceTest).
    static Path zipFiles(List<Path> files, Path target) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(target))) {
            int index = 1;
            for (Path file : files) {
                String entryName = String.format("%02d - %s", index++, file.getFileName());
                zip.putNextEntry(new ZipEntry(entryName));
                Files.copy(file, zip);
                zip.closeEntry();
            }
        }
        return target;
    }

    private static Instant lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException e) {
            return Instant.EPOCH;
        }
    }

    private static void deleteRecursively(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // already gone
        }
    }
}
