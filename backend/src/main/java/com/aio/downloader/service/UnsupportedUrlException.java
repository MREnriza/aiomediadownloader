package com.aio.downloader.service;

/**
 * Thrown when a pasted URL does not point at a supported platform.
 */
public class UnsupportedUrlException extends RuntimeException {

    public UnsupportedUrlException(String message) {
        super(message);
    }
}
