package com.aio.downloader.service;

/**
 * Thrown when yt-dlp is missing, fails, or times out.
 */
public class YtDlpException extends RuntimeException {

    public YtDlpException(String message) {
        super(message);
    }

    public YtDlpException(String message, Throwable cause) {
        super(message, cause);
    }
}
