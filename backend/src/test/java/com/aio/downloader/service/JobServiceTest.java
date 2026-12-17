package com.aio.downloader.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void zipsMultiplePlaylistFilesInOrder() throws IOException {
        Path first = Files.writeString(tempDir.resolve("first.mp4"), "aaa");
        Path second = Files.writeString(tempDir.resolve("second.mp4"), "bbb");

        Path zip = JobService.zipFiles(List.of(first, second), tempDir.resolve("out.zip"));

        try (ZipFile zipFile = new ZipFile(zip.toFile())) {
            List<String> entries = zipFile.stream().map(e -> e.getName()).toList();
            assertEquals(List.of("01 - first.mp4", "02 - second.mp4"), entries);
            assertEquals("bbb", new String(zipFile.getInputStream(zipFile.getEntry("02 - second.mp4")).readAllBytes()));
        }
    }
}
