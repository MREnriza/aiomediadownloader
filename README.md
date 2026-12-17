# AIO Downloader

Paste a link, pick a quality, get the video.

A small web app that downloads media from **YouTube, YouTube Music, X (Twitter),
Instagram, Facebook, Reddit, Bluesky, LinkedIn and SoundCloud**. It handles single
videos, batches of links and whole playlists.

- **Queue** – paste several links (one per line) and they download one after another.
- **Playlists** – playlist URLs download every item and are delivered as a single zip.
- **Preview** – title, thumbnail, duration and a quality picker before downloading.
- **Live progress** – per-job progress bars with speed, updated over SSE.
- **Light/dark theme** that follows your system, and **English, German, Spanish and French** UI.

Vue 3 + Tailwind frontend, Spring Boot backend, powered by
[yt-dlp](https://github.com/yt-dlp/yt-dlp) and ffmpeg.

## Supported platforms

| Platform       | Example URL                              |
| -------------- | ---------------------------------------- |
| YouTube        | `youtube.com/watch?v=…`, `youtu.be/…`, Shorts |
| YouTube Music  | `music.youtube.com/watch?v=…`             |
| X (Twitter)    | `x.com/user/status/…`                     |
| Instagram      | `instagram.com/reel/…`                    |
| Facebook       | `facebook.com/…`, `fb.watch/…`            |
| Reddit         | `reddit.com/r/…/comments/…`               |
| Bluesky        | `bsky.app/profile/…/post/…`               |
| LinkedIn       | `linkedin.com/posts/…`                    |
| SoundCloud     | `soundcloud.com/artist/track`             |

Spotify is **not** supported: its audio is DRM-protected and cannot be downloaded.

## Quick start

Requirements: **Java 17+**, **Maven 3.9+**, **Node 18+**, and
[`yt-dlp`](https://github.com/yt-dlp/yt-dlp) + [`ffmpeg`](https://ffmpeg.org/) on your `PATH`.

```powershell
# Windows, install the external tools once:
winget install yt-dlp.yt-dlp Gyan.FFmpeg

# then, from the repo root:
.\run.cmd
```

The script starts the backend (http://localhost:8080) and the frontend
(http://localhost:5173) together. Open the frontend URL and press Ctrl+C to stop both.

### Manual run

```bash
# terminal 1 – backend
cd backend
mvn spring-boot:run

# terminal 2 – frontend
cd frontend
npm install
npm run dev
```

## Configuration

Backend environment variables (all optional):

| Variable             | Default                | Purpose                                 |
| -------------------- | ---------------------- | --------------------------------------- |
| `PORT`               | `8080`                 | Backend port                            |
| `CORS_ORIGINS`       | `http://localhost:5173`| Comma-separated allowed frontend origins |
| `YTDLP_BINARY`       | `yt-dlp`               | yt-dlp executable                       |
| `FFMPEG_BINARY`      | `ffmpeg`               | ffmpeg executable                       |
| `COOKIES_FILE`       | *(empty)*              | `cookies.txt` for login-gated sites      |
| `MAX_CONCURRENT_JOBS` | `2`                    | Parallel downloads                      |
| `TEMP_DIR`           | system temp            | Where downloads are stored temporarily  |
| `JOB_TTL_MINUTES`    | `60`                   | How long finished jobs/files are kept    |

Frontend: copy `frontend/.env.example` to `.env` and set `VITE_API_URL` when the
backend is not reachable through the Vite proxy (leave it empty in development).

**Login-gated sites.** Instagram, LinkedIn and Facebook often require cookies.
Export a `cookies.txt` from your browser (e.g. with a "Get cookies.txt" extension) and
point `COOKIES_FILE` at it. Never commit cookies to the repository.

## For developers

### How it works

```
Vue (Vite) ── HTTP ──► Spring Boot ── ProcessBuilder ──► yt-dlp (+ ffmpeg)
     ▲                     │
     └──── SSE progress ───┘
```

1. `POST /api/info` runs `yt-dlp -J` and returns metadata + format options.
2. `POST /api/download` validates the URL against a platform allowlist (SSRF
   protection), creates a job and submits it to a bounded executor.
3. The frontend subscribes per job to `GET /api/download/{id}/progress` (SSE:
   `progress`, `done`, `failed` events).
4. `GET /api/download/{id}/file` streams the result; temp files are cleaned up
   after `JOB_TTL_MINUTES`.

### API

| Method | Path                         | Description                          |
| ------ | ---------------------------- | ------------------------------------ |
| GET    | `/api/health`                | Tool availability + supported platforms |
| POST   | `/api/info`                  | `{url}` → metadata and formats       |
| POST   | `/api/download`              | `{url, formatId}` → `{jobId}`         |
| GET    | `/api/download/{id}/progress`| SSE progress stream                  |
| GET    | `/api/download/{id}/file`    | Finished file (or playlist zip)       |

### Project structure

```
backend/   Spring Boot API – controller/, service/, model/, config/
frontend/  Vue 3 app – components/, composables/, i18n.js, platforms.js
run.ps1    Starts both servers (run.cmd is a wrapper)
```

### Build and test

```bash
cd backend && mvn test        # unit tests (platform allowlist, playlist zip)
cd backend && mvn package     # runnable jar in backend/target
cd frontend && npm run build  # static bundle in frontend/dist
```

## Deploy (free tiers)

- **Backend → [Render](https://render.com)**: new Web Service with `backend/Dockerfile`.
  The image bundles yt-dlp and ffmpeg. Set `CORS_ORIGINS` to your frontend URL.
- **Frontend → [Vercel](https://vercel.com)** (or Netlify/Cloudflare Pages): root
  directory `frontend`, build `npm run build`, output `dist`, set `VITE_API_URL`
  to the backend URL.

Free-tier caveats: instances sleep when idle (cold starts), have little RAM, and
YouTube may block datacenter IPs – downloads can fail when hosted even though they
work locally.

## Troubleshooting

- **`502 Could not run 'yt-dlp'`** – yt-dlp or ffmpeg is not on `PATH`; check `/api/health`.
- **Instagram/LinkedIn/Facebook fails** – provide `COOKIES_FILE` (see above).
- **Spotify link rejected** – intentionally; DRM-protected audio cannot be downloaded.
- **Port already in use** – stop the other process on 8080/5173 or set `PORT`.

## Legal

Only download content you own or have permission to use. Respect each platform's
terms of service and copyright.
