package com.aio.downloader.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The detector doubles as the SSRF allowlist, so both "recognises good URLs"
 * and "rejects everything else" behaviour matter.
 */
class PlatformDetectorTest {

    private final PlatformDetector detector = new PlatformDetector();

    @Test
    void detectsSupportedPlatforms() {
        assertEquals("YouTube", detector.detect("https://www.youtube.com/watch?v=abc"));
        assertEquals("YouTube Music", detector.detect("https://music.youtube.com/watch?v=abc"));
        assertEquals("SoundCloud", detector.detect("https://soundcloud.com/artist/track"));
        assertEquals("X (Twitter)", detector.detect("https://x.com/user/status/1"));
        assertEquals("Reddit", detector.detect("https://old.reddit.com/r/test/comments/x"));
        assertEquals("Bluesky", detector.detect("https://bsky.app/profile/a/post/b"));
        assertEquals("Facebook", detector.detect("https://fb.watch/abc"));
    }

    @Test
    void rejectsUnknownOrMalformedUrls() {
        assertNull(detector.detect("https://example.com/video"));
        assertNull(detector.detect("ftp://youtube.com/watch"));
        assertNull(detector.detect("not a url"));
        assertNull(detector.detect(""));
        assertNull(detector.detect(null));
    }

    @Test
    void doesNotMatchLookalikeDomains() {
        assertNull(detector.detect("https://notyoutube.com/watch?v=1"));
        assertNull(detector.detect("https://youtube.com.evil.example/watch"));
    }

    @Test
    void spotifyIsDetectedButRejectedWithReason() {
        assertEquals("Spotify", detector.detect("https://open.spotify.com/track/1"));
        UnsupportedUrlException e = assertThrows(UnsupportedUrlException.class,
                () -> detector.requireSupported("https://open.spotify.com/track/1"));
        assertTrue(e.getMessage().contains("DRM"));
    }

    @Test
    void directRedditVideoLinksAreRejectedWithGuidance() {
        UnsupportedUrlException e = assertThrows(UnsupportedUrlException.class,
                () -> detector.requireSupported("https://v.redd.it/abc123"));
        assertTrue(e.getMessage().contains("post URL"));
        // Normal Reddit links still pass.
        assertEquals("Reddit", detector.requireSupported("https://www.reddit.com/r/test/comments/x"));
    }

    @Test
    void requireSupportedPassesForKnownPlatform() {
        assertEquals("YouTube", detector.requireSupported("https://youtu.be/abc"));
    }
}
