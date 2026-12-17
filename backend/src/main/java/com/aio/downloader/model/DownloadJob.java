package com.aio.downloader.model;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * State of one in-flight download. Fields are volatile because the job is
 * updated by a worker thread and read by HTTP/SSE threads.
 */
public class DownloadJob {

    private final String id;
    private final String url;
    private final String formatId;
    private final Instant createdAt = Instant.now();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    private volatile JobStatus status = JobStatus.QUEUED;
    private volatile int percent;
    private volatile double speedBps;
    private volatile long etaSeconds = -1;
    private volatile String errorMessage;
    private volatile String fileName;
    private volatile Path filePath;
    private volatile Path workDir;
    private volatile Instant updatedAt = Instant.now();

    public DownloadJob(String id, String url, String formatId) {
        this.id = id;
        this.url = url;
        this.formatId = formatId;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getFormatId() {
        return formatId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
        touch();
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = Math.max(0, Math.min(100, percent));
        touch();
    }

    public double getSpeedBps() {
        return speedBps;
    }

    public void setSpeedBps(double speedBps) {
        this.speedBps = speedBps;
    }

    public long getEtaSeconds() {
        return etaSeconds;
    }

    public void setEtaSeconds(long etaSeconds) {
        this.etaSeconds = etaSeconds;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
        touch();
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Path getFilePath() {
        return filePath;
    }

    public void setFilePath(Path filePath) {
        this.filePath = filePath;
    }

    public Path getWorkDir() {
        return workDir;
    }

    public void setWorkDir(Path workDir) {
        this.workDir = workDir;
    }

    public List<SseEmitter> getEmitters() {
        return emitters;
    }

    public void addEmitter(SseEmitter emitter) {
        emitters.add(emitter);
    }

    public void removeEmitter(SseEmitter emitter) {
        emitters.remove(emitter);
    }
}
