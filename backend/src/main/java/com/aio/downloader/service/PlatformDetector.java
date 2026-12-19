package com.aio.downloader.service;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

/**
 * Detects which platform a URL belongs to and acts as the SSRF allowlist:
 * only URLs whose host matches a known platform are ever passed to yt-dlp.
 */
@Component
public class PlatformDetector {

    private record Platform(String name, List<String> domains) {
    }

    private record Blocked(String name, List<String> domains, String reason) {
    }

    // Order matters: more specific hosts (music.youtube.com) must come first.
    private static final List<Platform> PLATFORMS = List.of(
            new Platform("YouTube Music", List.of("music.youtube.com")),
            new Platform("YouTube", List.of("youtube.com", "youtu.be")),
            new Platform("X (Twitter)", List.of("x.com", "twitter.com")),
            new Platform("Instagram", List.of("instagram.com")),
            new Platform("Facebook", List.of("facebook.com", "fb.watch", "fb.com")),
            new Platform("Reddit", List.of("reddit.com", "redd.it")),
            new Platform("Bluesky", List.of("bsky.app", "bsky.social")),
            new Platform("LinkedIn", List.of("linkedin.com")),
            new Platform("SoundCloud", List.of("soundcloud.com"))
    );

    private static final List<Blocked> BLOCKED = List.of(
            new Blocked("Spotify", List.of("spotify.com"),
                    "Spotify is not supported: its audio is DRM-protected and cannot be downloaded. "
                            + "Try the same track on YouTube Music or SoundCloud instead."),
            new Blocked("Reddit media link", List.of("v.redd.it"),
                    "This is a direct Reddit video file link. Paste the Reddit post URL instead "
                            + "(reddit.com/r/.../comments/...), and note that Reddit downloads require "
                            + "cookies - see the README.")
    );

    /**
     * @return the platform display name, or {@code null} if the URL is unknown.
     */
    public String detect(String rawUrl) {
        String host = hostOf(rawUrl);
        if (host == null) {
            return null;
        }
        // Specific host rules (e.g. a platform's media host) win over the platform domain.
        for (Blocked blocked : BLOCKED) {
            if (matches(host, blocked.domains())) {
                return blocked.name();
            }
        }
        for (Platform platform : PLATFORMS) {
            if (matches(host, platform.domains())) {
                return platform.name();
            }
        }
        return null;
    }

    /**
     * Validates a URL and returns its platform name.
     *
     * @throws UnsupportedUrlException when the URL is unknown or explicitly unsupported
     */
    public String requireSupported(String url) {
        String platform = detect(url);
        if (platform == null) {
            throw new UnsupportedUrlException(
                    "Unsupported URL. Supported platforms: " + String.join(", ", supportedPlatforms()));
        }
        for (Blocked blocked : BLOCKED) {
            if (blocked.name().equals(platform)) {
                throw new UnsupportedUrlException(blocked.reason());
            }
        }
        return platform;
    }

    public List<String> supportedPlatforms() {
        return PLATFORMS.stream().map(Platform::name).toList();
    }

    private String hostOf(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            return null;
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            return null;
        }
        String host = uri.getHost();
        return host == null ? null : host.toLowerCase(Locale.ROOT);
    }

    private boolean matches(String host, List<String> domains) {
        for (String domain : domains) {
            if (host.equals(domain) || host.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }
}
