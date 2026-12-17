import youtube from './assets/logos/youtube.svg?raw'
import youtubemusic from './assets/logos/youtubemusic.svg?raw'
import x from './assets/logos/x.svg?raw'
import instagram from './assets/logos/instagram.svg?raw'
import facebook from './assets/logos/facebook.svg?raw'
import reddit from './assets/logos/reddit.svg?raw'
import bluesky from './assets/logos/bluesky.svg?raw'
import linkedin from './assets/logos/linkedin.svg?raw'
import soundcloud from './assets/logos/soundcloud.svg?raw'

/**
 * Single source of truth for the supported platforms: navbar hints,
 * the link-hint sidebar, URL detection and examples all read from this list.
 * Order matters: more specific hosts (music.youtube.com) must come first.
 */
export const PLATFORMS = [
  {
    key: 'youtubemusic',
    name: 'YouTube Music',
    color: '#FF0000',
    hosts: ['music.youtube.com'],
    examples: ['music.youtube.com/watch?v=…'],
    svg: youtubemusic,
  },
  {
    key: 'youtube',
    name: 'YouTube',
    color: '#FF0033',
    hosts: ['youtube.com', 'youtu.be'],
    examples: ['youtube.com/watch?v=…', 'youtu.be/…', 'youtube.com/shorts/…'],
    svg: youtube,
  },
  {
    key: 'x',
    name: 'X (Twitter)',
    color: '#FFFFFF',
    hosts: ['x.com', 'twitter.com'],
    examples: ['x.com/user/status/…'],
    svg: x,
  },
  {
    key: 'instagram',
    name: 'Instagram',
    color: '#E4405F',
    hosts: ['instagram.com'],
    examples: ['instagram.com/reel/…', 'instagram.com/p/…'],
    svg: instagram,
  },
  {
    key: 'facebook',
    name: 'Facebook',
    color: '#0866FF',
    hosts: ['facebook.com', 'fb.watch', 'fb.com'],
    examples: ['facebook.com/watch?v=…', 'fb.watch/…'],
    svg: facebook,
  },
  {
    key: 'reddit',
    name: 'Reddit',
    color: '#FF4500',
    hosts: ['reddit.com', 'redd.it'],
    examples: ['reddit.com/r/…/comments/…'],
    svg: reddit,
  },
  {
    key: 'bluesky',
    name: 'Bluesky',
    color: '#0285FF',
    hosts: ['bsky.app', 'bsky.social'],
    examples: ['bsky.app/profile/…/post/…'],
    svg: bluesky,
  },
  {
    key: 'linkedin',
    name: 'LinkedIn',
    color: '#0A66C2',
    hosts: ['linkedin.com'],
    examples: ['linkedin.com/posts/…'],
    svg: linkedin,
  },
  {
    key: 'soundcloud',
    name: 'SoundCloud',
    color: '#FF5500',
    hosts: ['soundcloud.com'],
    examples: ['soundcloud.com/artist/track'],
    svg: soundcloud,
  },
]

/** Adds a scheme when the user pasted a bare URL. */
export function normalizeUrl(raw) {
  const trimmed = (raw || '').trim()
  if (!trimmed) return ''
  return /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`
}

/**
 * Returns the matching platform entry for a URL, or null.
 */
export function detectPlatform(rawUrl) {
  if (!rawUrl || !rawUrl.trim()) return null
  let host
  try {
    host = new URL(normalizeUrl(rawUrl)).hostname.toLowerCase().replace(/^www\./, '')
  } catch {
    return null
  }
  for (const platform of PLATFORMS) {
    if (platform.hosts.some((h) => host === h || host.endsWith(`.${h}`))) {
      return platform
    }
  }
  return null
}
