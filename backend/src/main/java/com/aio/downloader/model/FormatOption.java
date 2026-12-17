package com.aio.downloader.model;

/**
 * A selectable download format shown in the quality picker.
 *
 * @param id             selector understood by the backend, e.g. "v:1080", "a:mp3" or "best"
 * @param label          display label, e.g. "1080p · MP4"
 * @param kind           "video" or "audio"
 * @param height         video height in pixels, or null for audio/best
 * @param approxSizeBytes estimated size in bytes, or null when unknown
 */
public record FormatOption(
        String id,
        String label,
        String kind,
        Integer height,
        Long approxSizeBytes) {
}
