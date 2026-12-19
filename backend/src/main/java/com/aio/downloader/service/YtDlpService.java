package com.aio.downloader.service;

import com.aio.downloader.model.FormatOption;
import com.aio.downloader.model.MediaInfo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thin wrapper around the yt-dlp CLI.
 */
@Service
public class YtDlpService {

    private static final Logger log = LoggerFactory.getLogger(YtDlpService.class);
    private static final String PROGRESS_PREFIX = "PROG ";
    private static final Pattern PLAYLIST_ITEM = Pattern.compile("Downloading item (\\d+) of (\\d+)");
    private static final Pattern PERCENT_LINE = Pattern.compile("\\[download]\\s+([\\d.]+)%");

    /** What /api/health reports about the cookies file - never the cookie values. */
    public record CookiesStatus(boolean configured, boolean fileExists, List<String> domains) {
    }

    @FunctionalInterface
    public interface ProgressListener {
        void onProgress(int percent, double speedBps, long etaSeconds);
    }

    private record ProcessResult(int exitCode, String errorTail) {
    }

    private final ObjectMapper mapper;

    @Value("${ytdlp.binary:yt-dlp}")
    private String ytDlpBinary;

    @Value("${ytdlp.ffmpeg:ffmpeg}")
    private String ffmpegBinary;

    @Value("${ytdlp.cookies-file:}")
    private String cookiesFile;

    /** Writable copy of the cookies file handed to yt-dlp (it rewrites the jar). */
    private String effectiveCookiesFile;

    @Value("${ytdlp.timeout-seconds:90}")
    private int timeoutSeconds;

    public YtDlpService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public boolean ytDlpAvailable() {
        return commandAvailable(ytDlpBinary, "--version");
    }

    public boolean ffmpegAvailable() {
        return commandAvailable(ffmpegBinary, "-version");
    }

    @PostConstruct
    void logCookiesStatus() {
        CookiesStatus status = cookiesStatus();
        if (!status.configured()) {
            log.info("COOKIES_FILE is not configured - platforms like YouTube/Reddit may refuse downloads");
        } else if (!status.fileExists()) {
            log.warn("COOKIES_FILE is set to '{}' but the file does not exist - cookies are ignored", cookiesFile);
        } else {
            log.info("COOKIES_FILE '{}' loaded, cookie domains: {}", cookiesFile, status.domains());
            effectiveCookiesFile = writableCookieCopy(Path.of(cookiesFile));
        }
    }

    /**
     * Render (and other hosts) mount secret files read-only, but yt-dlp saves
     * the cookie jar back after use - so it needs a writable copy.
     */
    private String writableCookieCopy(Path source) {
        Path copy = Path.of(System.getProperty("java.io.tmpdir"), "aio-downloader-cookies.txt");
        try {
            // A leftover copy may still be read-only from an earlier run - clear that first,
            // otherwise it cannot be replaced.
            if (Files.exists(copy) && !copy.toFile().setWritable(true)) {
                log.warn("Existing cookies copy at {} could not be made writable", copy);
            }
            Files.copy(source, copy, StandardCopyOption.REPLACE_EXISTING);
            // Files.copy keeps the DOS read-only flag on Windows - clear it.
            if (!copy.toFile().setWritable(true)) {
                log.warn("Could not make the cookies copy at {} writable", copy);
            }
            log.info("Using writable cookies copy at {}", copy);
            return copy.toString();
        } catch (IOException e) {
            log.warn("Could not copy cookies file to a writable location ({}), using it as-is", e.getMessage());
            return source.toString();
        }
    }

    /**
     * Inspects the cookies file for diagnostics (domain names only, never values).
     */
    public CookiesStatus cookiesStatus() {
        boolean configured = cookiesFile != null && !cookiesFile.isBlank();
        if (!configured) {
            return new CookiesStatus(false, false, List.of());
        }
        Path path = Path.of(cookiesFile);
        if (!Files.isRegularFile(path)) {
            return new CookiesStatus(true, false, List.of());
        }
        return new CookiesStatus(true, true, cookieDomains(path));
    }

    private List<String> cookieDomains(Path path) {
        try (var lines = Files.lines(path, StandardCharsets.UTF_8)) {
            return lines
                    .map(YtDlpService::stripHttpOnlyPrefix)
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.split("\t"))
                    .filter(parts -> parts.length >= 7)
                    .map(parts -> parts[0])
                    .distinct()
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.warn("Could not read cookies file '{}': {}", path, e.getMessage());
            return List.of();
        }
    }

    /** Netscape cookie files mark HttpOnly cookies with a "#HttpOnly_" domain prefix. */
    private static String stripHttpOnlyPrefix(String line) {
        return line.startsWith("#HttpOnly_") ? line.substring("#HttpOnly_".length()) : line;
    }

    private boolean commandAvailable(String binary, String flag) {
        try {
            run(List.of(binary, flag), Duration.ofSeconds(15));
            return true;
        } catch (YtDlpException e) {
            log.warn("Command not available: {} ({})", binary, e.getMessage());
            return false;
        }
    }

    public MediaInfo fetchInfo(String url, String platform) {
        List<String> cmd = new ArrayList<>(List.of(
                ytDlpBinary, "-J", "--flat-playlist", "--no-warnings", "--socket-timeout", "15"));
        addCookies(cmd);
        cmd.add(url);

        String json = run(cmd, Duration.ofSeconds(timeoutSeconds));
        try {
            JsonNode root = mapper.readTree(json);
            String title = root.path("title").asText("");
            String thumbnail = root.path("thumbnail").asText("");
            if (thumbnail.isBlank() && root.path("thumbnails").isArray() && !root.path("thumbnails").isEmpty()) {
                thumbnail = root.path("thumbnails").get(root.path("thumbnails").size() - 1).path("url").asText("");
            }
            String uploader = root.path("uploader").asText(root.path("channel").asText(""));

            JsonNode entries = root.path("entries");
            boolean playlist = entries.isArray() && !entries.isEmpty();
            if (playlist) {
                // Flat playlist info has no per-entry formats; offer collection-wide choices.
                List<FormatOption> formats = List.of(
                        new FormatOption("best", "Best quality · all items", "video", null, null),
                        new FormatOption("a:mp3", "Audio only · MP3 (all items)", "audio", null, null));
                return new MediaInfo(url, platform, title.isBlank() ? "Playlist" : title,
                        thumbnail, null, uploader, true, entries.size(), formats);
            }

            Double duration = root.hasNonNull("duration") ? root.get("duration").asDouble() : null;
            List<FormatOption> formats = buildFormats(root.path("formats"));
            return new MediaInfo(
                    url,
                    platform,
                    title.isBlank() ? "Untitled" : title,
                    thumbnail,
                    duration,
                    uploader,
                    false,
                    1,
                    formats);
        } catch (IOException e) {
            throw new YtDlpException("Could not parse yt-dlp output", e);
        }
    }

    /**
     * Downloads the media into {@code workDir} and returns every produced file
     * (one for a single video, many for a playlist), ordered by download time.
     */
    public List<Path> download(String url, String formatId, Path workDir, ProgressListener listener) {
        List<String> cmd = new ArrayList<>(List.of(
                ytDlpBinary,
                "--newline",
                "--no-warnings",
                "--ignore-errors",
                "--socket-timeout", "15",
                "--progress-template",
                // "download:" is a yt-dlp type selector (stripped from output); PROG is our marker.
                "download:" + PROGRESS_PREFIX + "%(info.playlist_index)s|%(progress.downloaded_bytes)s|"
                        + "%(progress.total_bytes)s|%(progress.total_bytes_estimate)s|"
                        + "%(progress.speed)s|%(progress.eta)s",
                "--merge-output-format", "mp4",
                "-o", workDir.resolve("%(title).100B [%(id)s].%(ext)s").toString()));

        if (formatId != null && formatId.startsWith("a:")) {
            cmd.add("-x");
            cmd.add("--audio-format");
            cmd.add("mp3");
            cmd.add("-f");
            cmd.add("bestaudio/best");
        } else if (formatId != null && formatId.startsWith("v:")) {
            int height;
            try {
                height = Integer.parseInt(formatId.substring(2));
            } catch (NumberFormatException e) {
                throw new YtDlpException("Invalid format id: " + formatId);
            }
            cmd.add("-f");
            cmd.add("bv*[height<=" + height + "]+ba/b[height<=" + height + "]/b");
        } else {
            cmd.add("-f");
            cmd.add("b/bv*+ba");
        }

        addCookies(cmd);
        cmd.add(url);

        ProcessResult result = runStreaming(cmd, listener);
        List<Path> files = listOutputFiles(workDir);

        if (files.isEmpty()) {
            if (result.exitCode() == 0) {
                throw new YtDlpException("Download finished but no output file was found");
            }
            throw new YtDlpException("yt-dlp failed: " + result.errorTail());
        }
        if (result.exitCode() != 0) {
            log.warn("yt-dlp exited with {} but produced {} file(s); delivering them anyway",
                    result.exitCode(), files.size());
        }
        return files;
    }

    private List<Path> listOutputFiles(Path workDir) {
        try (var files = Files.list(workDir)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().endsWith(".part"))
                    .sorted(Comparator.comparingLong(p -> p.toFile().lastModified()))
                    .toList();
        } catch (IOException e) {
            throw new YtDlpException("Could not inspect output directory", e);
        }
    }

    private void addCookies(List<String> cmd) {
        if (effectiveCookiesFile != null && Files.isRegularFile(Path.of(effectiveCookiesFile))) {
            cmd.add("--cookies");
            cmd.add(effectiveCookiesFile);
        }
    }

    private List<FormatOption> buildFormats(JsonNode formatsNode) {
        List<FormatOption> options = new ArrayList<>();
        if (formatsNode.isArray()) {
            TreeSet<Integer> heights = new TreeSet<>(Comparator.reverseOrder());
            for (JsonNode f : formatsNode) {
                boolean hasVideo = !"none".equals(f.path("vcodec").asText("none"));
                int height = f.path("height").asInt(0);
                if (hasVideo && height > 0) {
                    heights.add(height);
                }
            }
            int added = 0;
            for (int height : heights) {
                if (added++ >= 8) {
                    break;
                }
                long size = estimateSize(formatsNode, height);
                options.add(new FormatOption("v:" + height, height + "p · MP4", "video", height, size > 0 ? size : null));
            }
        }
        options.add(new FormatOption("a:mp3", "Audio only · MP3", "audio", null, null));
        if (options.size() == 1) {
            options.add(0, new FormatOption("best", "Best quality", "video", null, null));
        }
        return options;
    }

    private long estimateSize(JsonNode formatsNode, int height) {
        long bestVideo = 0;
        long bestAudio = 0;
        for (JsonNode f : formatsNode) {
            boolean hasVideo = !"none".equals(f.path("vcodec").asText("none"));
            boolean hasAudio = !"none".equals(f.path("acodec").asText("none"));
            long size = sizeOf(f);
            if (hasVideo && f.path("height").asInt(0) == height) {
                bestVideo = Math.max(bestVideo, size);
            }
            if (hasAudio && !hasVideo) {
                bestAudio = Math.max(bestAudio, size);
            }
        }
        return bestVideo == 0 ? 0 : bestVideo + bestAudio;
    }

    private long sizeOf(JsonNode f) {
        long size = f.path("filesize").asLong(0);
        if (size <= 0) {
            size = f.path("filesize_approx").asLong(0);
        }
        return size;
    }

    /**
     * Runs a command to completion (stdout captured via temp files to avoid
     * pipe-buffer deadlocks) and returns stdout.
     */
    private String run(List<String> command, Duration timeout) {
        Path out = null;
        Path err = null;
        try {
            out = Files.createTempFile("ytdlp-out-", ".txt");
            err = Files.createTempFile("ytdlp-err-", ".txt");
            ProcessBuilder pb = newProcessBuilder(command);
            pb.redirectOutput(out.toFile());
            pb.redirectError(err.toFile());
            Process process = pb.start();
            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new YtDlpException("yt-dlp timed out after " + timeout.toSeconds() + "s");
            }
            String stdout = readLenient(out);
            String stderr = readLenient(err);
            if (process.exitValue() != 0) {
                throw new YtDlpException(cleanError(stderr, stdout));
            }
            return stdout;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new YtDlpException("Interrupted while running yt-dlp");
        } catch (IOException e) {
            throw new YtDlpException("Could not run '" + command.get(0) + "': " + e.getMessage(), e);
        } finally {
            deleteQuietly(out);
            deleteQuietly(err);
        }
    }

    private ProcessResult runStreaming(List<String> command, ProgressListener listener) {
        Process process = null;
        try {
            ProcessBuilder pb = newProcessBuilder(command);
            pb.redirectErrorStream(true);
            process = pb.start();

            Deque<String> tail = new ArrayDeque<>();
            int playlistTotal = 0;
            int currentIndex = 0;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    Matcher item = PLAYLIST_ITEM.matcher(line);
                    if (item.find()) {
                        currentIndex = Integer.parseInt(item.group(1));
                        playlistTotal = Integer.parseInt(item.group(2));
                        continue;
                    }
                    if (line.startsWith(PROGRESS_PREFIX)) {
                        parseProgress(line.substring(PROGRESS_PREFIX.length()), playlistTotal, currentIndex, listener);
                        continue;
                    }
                    // Fallback when the progress template fields are NA (e.g. DASH streams):
                    // use the plain percentage from yt-dlp's default progress lines.
                    Matcher percent = PERCENT_LINE.matcher(line);
                    if (percent.find()) {
                        int itemPercent = (int) Math.round(Double.parseDouble(percent.group(1)));
                        emitProgress(itemPercent, 0, -1, playlistTotal, currentIndex, listener);
                        continue;
                    }
                    if (!line.isBlank()) {
                        tail.addLast(line);
                        if (tail.size() > 8) {
                            tail.removeFirst();
                        }
                    }
                }
            }

            int exit = process.waitFor();
            return new ProcessResult(exit, cleanError(String.join("\n", tail), ""));
        } catch (IOException e) {
            throw new YtDlpException("Could not run yt-dlp: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            throw new YtDlpException("Download was interrupted");
        }
    }

    private void parseProgress(String payload, int playlistTotal, int currentIndex, ProgressListener listener) {
        String[] parts = payload.split("\\|", -1);
        if (parts.length < 6) {
            return;
        }
        int index = (int) parseNumber(parts[0]);
        double downloaded = parseNumber(parts[1]);
        double total = parseNumber(parts[2]);
        if (total <= 0) {
            total = parseNumber(parts[3]);
        }
        double speed = parseNumber(parts[4]);
        double eta = parseNumber(parts[5]);

        int itemPercent = total > 0 ? (int) Math.min(100, Math.round(downloaded * 100.0 / total)) : 0;
        int idx = index > 0 ? index : currentIndex;
        emitProgress(itemPercent, speed, (long) eta, playlistTotal, idx, listener);
    }

    private void emitProgress(int itemPercent, double speed, long eta,
                              int playlistTotal, int currentIndex, ProgressListener listener) {
        int overall;
        if (playlistTotal > 1 && currentIndex >= 1) {
            overall = (int) Math.min(100,
                    Math.round(((currentIndex - 1) + itemPercent / 100.0) * 100.0 / playlistTotal));
        } else {
            overall = itemPercent;
        }
        listener.onProgress(overall, speed, eta);
    }

    private double parseNumber(String s) {
        if (s == null) {
            return 0;
        }
        s = s.trim();
        if (s.isEmpty() || "NA".equalsIgnoreCase(s)) {
            return 0;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String cleanError(String stderr, String stdout) {
        String text = (stderr == null || stderr.isBlank()) ? stdout : stderr;
        if (text == null) {
            return "yt-dlp failed";
        }
        String stripped = text.replaceAll("\u001B\\[[;\\d]*m", "").strip();
        String[] lines = stripped.split("\\R");
        int from = Math.max(0, lines.length - 5);
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(lines[i].strip());
            }
        }
        return sb.length() == 0 ? "yt-dlp failed" : sb.toString() + hintFor(stripped);
    }

    /**
     * Extra explanation for the most common yt-dlp failures.
     */
    private String hintFor(String output) {
        if (output.contains("Sign in to confirm") || output.contains("Failed to extract any player response")) {
            return "\nYouTube is asking this server to sign in. Add a cookies.txt via COOKIES_FILE "
                    + "(see the README) or try another platform.";
        }
        if (output.contains("Account authentication is required")) {
            return "\nReddit is asking for a login. Add reddit.com cookies to your cookies.txt "
                    + "via COOKIES_FILE (see the README).";
        }
        if (output.contains("HTTP Error 403")) {
            return "\nThe site is blocking this server. Adding cookies via COOKIES_FILE often helps "
                    + "(see the README).";
        }
        return "";
    }

    /** yt-dlp on Windows writes in the console encoding - force UTF-8 instead. */
    private ProcessBuilder newProcessBuilder(List<String> command) {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.environment().put("PYTHONUTF8", "1");
        pb.environment().put("PYTHONIOENCODING", "utf-8");
        return pb;
    }

    /** Reads as UTF-8, replacing undecodable bytes instead of throwing. */
    private static String readLenient(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
