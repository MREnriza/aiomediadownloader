package com.aio.downloader.model;

import java.util.List;

/**
 * Metadata preview for a media URL. A playlist is reported with
 * {@code playlist = true} and its entry count; formats then describe the
 * whole collection rather than a single video.
 */
public record MediaInfo(
        String url,
        String platform,
        String title,
        String thumbnail,
        Double durationSeconds,
        String uploader,
        boolean playlist,
        int entryCount,
        List<FormatOption> formats) {
}
