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

# then, from the repo root (or just double-click start.cmd):
.\start.cmd
```

The script starts the backend (http://localhost:8080) and the frontend
(http://localhost:5173) together, opens the browser and keeps running until you
press Ctrl+C. Want a desktop shortcut? Run once:

```powershell
powershell -ExecutionPolicy Bypass -File .\create-shortcut.ps1
```

That puts an **AIO Downloader** shortcut on your desktop - double-click it and
the site opens.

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
Dockerfile Full-stack image: frontend baked into the backend jar (used by Render)
render.yaml Render blueprint for the free deployment
run.ps1    Starts both dev servers; start.cmd is the double-click launcher
```

### Build and test

```bash
cd backend && mvn test        # unit tests (platform allowlist, playlist zip)
cd backend && mvn package     # runnable jar in backend/target
cd frontend && npm run build  # static bundle in frontend/dist
```

## Deploy (free tier)

The repo ships a **single-service** deployment: one Docker image containing the
Vue frontend, the Spring Boot API, yt-dlp and ffmpeg. One URL serves the whole
site, and there are no frontend/backend URLs or CORS settings to wire up.

1. Push the repo to GitHub.
2. Create a free account at [Render](https://render.com) (sign in with GitHub).
3. In Render choose **New → Blueprint**, pick this repo and click **Deploy**.
   [`render.yaml`](render.yaml) configures the free plan, the Dockerfile and the
   health check at `/api/health`.
4. Render builds the image and gives you a URL like
   `https://aio-downloader.onrender.com` - that's the whole app.

Free-tier caveats: instances sleep when idle (the first visit afterwards takes
about a minute), have little RAM, and YouTube may block datacenter IPs -
downloads can fail when hosted even though they work locally. Redeploy whenever
you want a newer yt-dlp.

### Cookies for YouTube / Reddit (usually needed when hosted)

YouTube blocks datacenter IPs with "Sign in to confirm you're not a bot" or
"Failed to extract any player response", and Reddit now requires a login
("Account authentication is required"). Cookies fix both:

1. In a browser, sign in - preferably with a **throwaway account**, not your
   main one - and export cookies with an extension like "Get cookies.txt
   LOCALLY", once per site (youtube.com, reddit.com, ...).
2. Merge the exports into one `cookies.txt` - they are plain text, so just
   concatenate them; yt-dlp only sends each cookie to its own domain.
3. Render dashboard → your service → **Environment** → **Secret Files** → add a
   file named `cookies.txt` with that content.
4. Redeploy. `render.yaml` already sets `COOKIES_FILE=/etc/secrets/cookies.txt`,
   and the image ships Deno for YouTube's JavaScript challenges.

Cookies expire after a while - just repeat these steps when downloads start
failing again.

Not sure whether Render picked the file up? Open `https://<your-url>/api/health`:
it reports whether `COOKIES_FILE` is configured, whether the file exists and
which domains it contains (never the cookie values).

## Troubleshooting

- **`502 Could not run 'yt-dlp'`** – yt-dlp or ffmpeg is not on `PATH`; check `/api/health`.
- **YouTube: "Sign in to confirm you're not a bot" / "Failed to extract any player response"** –
  YouTube is blocking the server (typical for hosted/datacenter IPs). Export a
  `cookies.txt` and point `COOKIES_FILE` at it (see Deploy above). Use a throwaway
  Google account, not your main one.
- **Reddit: "Account authentication is required"** – Reddit needs login cookies;
  add reddit.com cookies to your `cookies.txt` (see Deploy above).
- **Reddit: `v.redd.it/...` link fails with 403** – that is the raw video file
  link. Paste the post URL instead (`reddit.com/r/.../comments/...`).
- **Instagram/LinkedIn/Facebook fails** – provide `COOKIES_FILE` (see above).
- **Spotify link rejected** – intentionally; DRM-protected audio cannot be downloaded.
- **Port already in use** – stop the other process on 8080/5173 or set `PORT`.

## Legal

Only download content you own or have permission to use. Respect each platform's
terms of service and copyright.
