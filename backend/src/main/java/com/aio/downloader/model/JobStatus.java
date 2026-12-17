package com.aio.downloader.model;

/**
 * Lifecycle of a download job: it waits in the executor queue (QUEUED),
 * is being downloaded (RUNNING), and ends as DONE or ERROR.
 */
public enum JobStatus {
    QUEUED,
    RUNNING,
    DONE,
    ERROR
}
