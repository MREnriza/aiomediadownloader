<script setup>
import { ref, watch } from 'vue'
import { formatBytes } from '../utils/format'
import { useI18n } from '../i18n'

const props = defineProps({
  formats: { type: Array, required: true },
  disabled: { type: Boolean, default: false },
})
const emit = defineEmits(['download'])
const { t } = useI18n()

const selected = ref('')

// Default to the best quality whenever a new format list arrives.
watch(
  () => props.formats,
  (formats) => {
    selected.value = formats?.[0]?.id ?? ''
  },
  { immediate: true },
)

function sizeLabel(format) {
  return format.approxSizeBytes ? ` (~${formatBytes(format.approxSizeBytes)})` : ''
}
</script>

<template>
  <section class="space-y-3 rounded-2xl border border-line bg-card p-4">
    <label for="quality" class="text-xs uppercase tracking-wider text-muted">{{ t('quality.label') }}</label>
    <div class="flex flex-col gap-3 sm:flex-row">
      <select
        id="quality"
        v-model="selected"
        class="flex-1 rounded-xl border border-line bg-surface px-3 py-3 text-body outline-none focus:border-accent/60"
      >
        <option v-for="format in formats" :key="format.id" :value="format.id">
          {{ format.label }}{{ sizeLabel(format) }}
        </option>
      </select>
      <button
        :disabled="disabled || !selected"
        class="rounded-xl bg-accent px-6 py-3 font-semibold text-onaccent transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-40"
        @click="emit('download', selected)"
      >
        {{ disabled ? t('quality.downloading') : t('quality.download') }}
      </button>
    </div>
  </section>
</template>
