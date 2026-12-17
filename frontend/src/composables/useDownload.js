import { reactive, ref } from 'vue'
import { useI18n } from '../i18n'

/**
 * Download state for the app: the metadata preview plus a queue of jobs.
 * Every job follows its own Server-Sent Events stream, so several downloads
 * can run (or wait) at the same time. The backend limits concurrency.
 */

const API = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')

async function request(path, body) {
  const res = await fetch(`${API}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.error || `Request failed (${res.status})`)
  return data
}

let jobCounter = 0

export function useDownload() {
  const { t } = useI18n()
  const info = ref(null)
  const infoError = ref('')
  const loadingInfo = ref(false)
  const starting = ref(false)
  const queue = ref([])
  const sources = new Map()

  function closeStream(key) {
    const source = sources.get(key)
    if (source) {
      source.close()
      sources.delete(key)
    }
  }

  async function fetchInfo(url) {
    info.value = null
    infoError.value = ''
    loadingInfo.value = true
    try {
      info.value = await request('/api/info', { url })
    } catch (e) {
      infoError.value = e.message
    } finally {
      loadingInfo.value = false
    }
  }

  function listen(entry) {
    const source = new EventSource(`${API}/api/download/${entry.jobId}/progress`)
    sources.set(entry.key, source)

    source.addEventListener('progress', (e) => {
      Object.assign(entry, JSON.parse(e.data))
    })
    source.addEventListener('done', (e) => {
      const data = JSON.parse(e.data)
      Object.assign(entry, { status: 'DONE', percent: 100, fileUrl: `${API}${data.fileUrl}` })
      closeStream(entry.key)
    })
    source.addEventListener('failed', (e) => {
      Object.assign(entry, { status: 'ERROR', error: JSON.parse(e.data).message })
      closeStream(entry.key)
    })
    source.onerror = () => {
      if (entry.status === 'RUNNING' || entry.status === 'QUEUED') {
        Object.assign(entry, { status: 'ERROR', error: t('queue.lost') })
      }
      closeStream(entry.key)
    }
  }

  async function enqueue(url, formatId = 'best', label = '') {
    const entry = reactive({
      key: ++jobCounter,
      jobId: null,
      label: label || url,
      url,
      status: 'QUEUED',
      percent: 0,
      speedBps: 0,
      etaSeconds: -1,
      fileUrl: null,
      error: null,
    })
    queue.value.push(entry)
    try {
      const { jobId } = await request('/api/download', { url, formatId })
      entry.jobId = jobId
      listen(entry)
    } catch (e) {
      Object.assign(entry, { status: 'ERROR', error: e.message })
    }
    return entry
  }

  async function enqueueMany(urls) {
    for (const url of urls) {
      await enqueue(url, 'best')
    }
  }

  async function startFromPreview(formatId) {
    if (!info.value || starting.value) return
    starting.value = true
    try {
      await enqueue(info.value.url, formatId, info.value.title)
    } finally {
      starting.value = false
    }
  }

  function clearFinished() {
    for (const entry of queue.value) {
      if (entry.status === 'DONE' || entry.status === 'ERROR') closeStream(entry.key)
    }
    queue.value = queue.value.filter((entry) => entry.status !== 'DONE' && entry.status !== 'ERROR')
  }

  function clearPreview() {
    info.value = null
    infoError.value = ''
  }

  return {
    info,
    infoError,
    loadingInfo,
    starting,
    queue,
    fetchInfo,
    enqueueMany,
    startFromPreview,
    clearFinished,
    clearPreview,
  }
}
