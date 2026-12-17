<script setup>
import { useI18n } from '../i18n'

const { t } = useI18n()
</script>

<!-- Purely decorative skeleton shown while /api/info is loading: pulsing blocks
     mimicking the preview card plus an endlessly sliding progress bar. -->
<template>
  <div class="space-y-4 rounded-2xl border border-line bg-card p-4">
    <div class="flex items-center gap-3 text-sm text-muted">
      <span class="h-4 w-4 animate-spin rounded-full border-2 border-line border-t-accent"></span>
      {{ t('loading.fetching') }}
    </div>

    <div class="flex flex-col gap-4 sm:flex-row">
      <div class="h-32 w-full animate-pulse rounded-xl bg-line/60 sm:h-auto sm:w-48"></div>
      <div class="flex-1 space-y-3 py-2">
        <div class="h-3 w-24 animate-pulse rounded bg-line/60"></div>
        <div class="h-4 w-3/4 animate-pulse rounded bg-line/60"></div>
        <div class="h-3 w-1/2 animate-pulse rounded bg-line/60"></div>
      </div>
    </div>

    <div class="h-1.5 overflow-hidden rounded-full bg-line/40">
      <div class="h-full w-1/3 animate-slide rounded-full bg-accent"></div>
    </div>
  </div>
</template>
