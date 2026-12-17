package com.aio.downloader.model.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for {@code POST /api/download}: a URL plus a format id from the info response. */
public record DownloadRequest(
        @NotBlank(message = "url is required") String url,
        @NotBlank(message = "formatId is required") String formatId) {
}
