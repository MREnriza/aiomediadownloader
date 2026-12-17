package com.aio.downloader.model.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for {@code POST /api/info}. */
public record InfoRequest(@NotBlank(message = "url is required") String url) {
}
