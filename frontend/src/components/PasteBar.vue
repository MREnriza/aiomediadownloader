<script setup>
import { computed } from 'vue'
import { detectPlatform } from '../platforms'
import { useI18n } from '../i18n'

const props = defineProps({
  modelValue: { type: String, default: '' },
  loading: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue', 'submit'])
const { t } = useI18n()

const lines = computed(() =>
  props.modelValue
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean),
)
const platform = computed(() => (lines.value.length === 1 ? detectPlatform(lines.value[0]) : null))

function onSubmit() {
  if (lines.value.length && !props.loading) emit('submit')
}
</script>

<template>
  <form class="space-y-2" @submit.prevent="onSubmit">
    <div class="flex flex-col gap-3 sm:flex-row">
      <div class="relative flex-1">
        <textarea
          :value="modelValue"
          rows="2"
          spellcheck="false"
          autocomplete="off"
          :placeholder="t('paste.placeholder')"
          class="w-full resize-none rounded-xl border border-line bg-card px-4 py-3.5 pr-10 text-strong outline-none transition placeholder:text-muted/60 focus:border-accent/60 focus:ring-2 focus:ring-accent/20"
          @input="emit('update:modelValue', $event.target.value)"
          @keydown.enter.exact.prevent="onSubmit"
        ></textarea>
        <button
          v-if="modelValue"
          type="button"
          class="absolute right-3 top-4 text-muted transition hover:text-strong"
          :aria-label="t('paste.clear')"
          @click="emit('update:modelValue', '')"
        >
          ✕
        </button>
      </div>
      <button
        type="submit"
        :disabled="!lines.length || loading"
        class="self-start rounded-xl bg-accent px-6 py-3.5 font-semibold text-onaccent transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-40"
      >
        {{ loading ? t('paste.fetching') : lines.length > 1 ? t('paste.queue', { n: lines.length }) : t('paste.fetch') }}
      </button>
    </div>
    <p class="h-4 text-xs text-muted">
      <template v-if="platform">
        {{ t('paste.detected') }}
        <span :style="{ color: platform.color }">{{ platform.name }}</span>
      </template>
      <template v-else-if="lines.length > 1">{{ t('paste.batchHint', { n: lines.length }) }}</template>
    </p>
  </form>
</template>
