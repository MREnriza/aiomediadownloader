<script setup>
import { formatSpeed } from '../utils/format'
import { useI18n } from '../i18n'

defineProps({
  queue: { type: Array, required: true },
})
const emit = defineEmits(['clear'])
const { t } = useI18n()

// Maps job statuses to translation keys.
const statusKeys = {
  QUEUED: 'queue.queued',
  RUNNING: 'queue.running',
  DONE: 'queue.done',
  ERROR: 'queue.failed',
}

function statusLabel(entry) {
  return statusKeys[entry.status] ? t(statusKeys[entry.status]) : entry.status
}

function statusClass(entry) {
  if (entry.status === 'ERROR') return 'text-red-600 dark:text-red-400'
  if (entry.status === 'DONE') return 'text-emerald-600 dark:text-emerald-300'
  return 'text-muted'
}
</script>

<template>
  <section v-if="queue.length" class="space-y-3">
    <div class="flex items-center justify-between">
      <h2 class="text-xs uppercase tracking-wider text-muted">{{ t('queue.title', { n: queue.length }) }}</h2>
      <button class="text-xs text-muted transition hover:text-strong" @click="emit('clear')">
        {{ t('queue.clearFinished') }}
      </button>
    </div>

    <ul class="space-y-2">
      <li v-for="entry in queue" :key="entry.key" class="space-y-2 rounded-xl border border-line bg-card p-3">
        <div class="flex items-center justify-between gap-3 text-sm">
          <span class="truncate text-strong" :title="entry.label">{{ entry.label }}</span>
          <span class="shrink-0 text-xs uppercase tracking-wide" :class="statusClass(entry)">
            {{ statusLabel(entry) }}
          </span>
        </div>

        <div class="h-1.5 overflow-hidden rounded-full bg-line/50">
          <div
            class="h-full rounded-full transition-all duration-300"
            :class="entry.status === 'ERROR' ? 'bg-red-500' : 'bg-accent'"
            :style="{ width: `${entry.percent || 0}%` }"
          ></div>
        </div>

        <div class="flex items-center justify-between text-xs text-muted">
          <span class="font-mono">
            <template v-if="entry.status === 'RUNNING'">{{ formatSpeed(entry.speedBps) }}</template>
            <template v-else-if="entry.status === 'QUEUED'">{{ t('queue.waiting') }}</template>
          </span>
          <span class="font-mono">{{ entry.status === 'RUNNING' ? `${entry.percent}%` : '' }}</span>
          <a
            v-if="entry.status === 'DONE'"
            :href="entry.fileUrl"
            class="rounded-lg border border-emerald-500/30 bg-emerald-500/15 px-3 py-1 font-medium text-emerald-700 transition hover:bg-emerald-500/25 dark:text-emerald-300"
          >
            {{ t('queue.save') }}
          </a>
        </div>

        <p v-if="entry.error" class="whitespace-pre-line text-xs text-red-500 dark:text-red-400">{{ entry.error }}</p>
      </li>
    </ul>
  </section>
</template>
