/** Human-readable size, e.g. formatBytes(1536) -> "1.5 KB". */
export function formatBytes(bytes) {
  if (!bytes || bytes <= 0) return '–'
  const units = ['B', 'KB', 'MB', 'GB']
  let value = bytes
  let unit = 0
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024
    unit++
  }
  return `${value.toFixed(value >= 100 || unit === 0 ? 0 : 1)} ${units[unit]}`
}

/** Transfer speed, e.g. "4.2 MB/s". */
export function formatSpeed(bytesPerSecond) {
  if (!bytesPerSecond || bytesPerSecond <= 0) return '–'
  return `${formatBytes(bytesPerSecond)}/s`
}

/** Seconds -> "m:ss" or "h:mm:ss" (used for video length and ETA). */
export function formatDuration(totalSeconds) {
  if (totalSeconds == null || totalSeconds < 0) return ''
  const s = Math.round(totalSeconds)
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  const mm = h > 0 ? String(m).padStart(2, '0') : String(m)
  const ss = String(sec).padStart(2, '0')
  return h > 0 ? `${h}:${mm}:${ss}` : `${mm}:${ss}`
}
