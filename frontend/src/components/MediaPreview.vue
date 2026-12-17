<script setup>
import { computed } from 'vue'
import { formatDuration } from '../utils/format'
import { useI18n } from '../i18n'

const props = defineProps({
  info: { type: Object, required: true },
})
const { t } = useI18n()

const duration = computed(() => formatDuration(props.info.durationSeconds))
</script>

<template>
  <article class="flex flex-col gap-4 rounded-2xl border border-line bg-card p-4 sm:flex-row">
    <img
      v-if="info.thumbnail"
      :src="info.thumbnail"
      alt=""
      referrerpolicy="no-referrer"
      class="h-32 w-full rounded-xl border border-line object-cover sm:h-auto sm:w-48"
    />
    <div class="min-w-0 flex-1 space-y-2 self-center">
      <div class="flex flex-wrap items-center gap-2 text-xs">
        <span class="rounded-full border border-accent/20 bg-accent/10 px-2 py-0.5 text-accent">{{ info.platform }}</span>
        <span v-if="info.playlist" class="rounded-full border border-accent/20 bg-accent/10 px-2 py-0.5 text-accent">
          {{ t('preview.playlist', { n: info.entryCount }) }}
        </span>
        <span v-if="duration" class="text-muted">{{ duration }}</span>
      </div>
      <h2 class="line-clamp-2 font-semibold leading-snug text-strong">{{ info.title }}</h2>
      <p v-if="info.uploader" class="truncate text-sm text-muted">{{ info.uploader }}</p>
    </div>
  </article>
</template>
