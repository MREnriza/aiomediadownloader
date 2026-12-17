<script setup>
import { useI18n } from '../i18n'
import { useTheme } from '../composables/useTheme'

const { locale, setLocale, t, languages } = useI18n()
const { theme, toggle } = useTheme()
</script>

<template>
  <header class="sticky top-0 z-10 border-b border-line bg-surface/80 backdrop-blur">
    <div class="mx-auto flex h-16 max-w-6xl items-center gap-2 px-4">
      <div class="flex items-center gap-2.5">
        <span class="grid h-8 w-8 place-items-center rounded-lg border border-accent/30 bg-accent/10 text-accent">
          <svg viewBox="0 0 24 24" class="h-4 w-4" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 3v12" />
            <path d="m7 10 5 5 5-5" />
            <path d="M5 21h14" />
          </svg>
        </span>
        <span class="font-semibold tracking-tight text-strong">AIO<span class="text-accent">DL</span></span>
      </div>

      <div class="ml-auto flex items-center gap-2">
        <label class="sr-only" for="language">{{ t('lang.label') }}</label>
        <select
          id="language"
          :value="locale"
          class="rounded-lg border border-line bg-card px-2 py-1.5 text-sm text-body outline-none focus:border-accent/60"
          @change="setLocale($event.target.value)"
        >
          <option v-for="language in languages" :key="language.code" :value="language.code">
            {{ language.label }}
          </option>
        </select>

        <button
          type="button"
          class="grid h-9 w-9 place-items-center rounded-lg border border-line bg-card text-muted transition hover:text-strong"
          :title="theme === 'dark' ? t('theme.toLight') : t('theme.toDark')"
          :aria-label="theme === 'dark' ? t('theme.toLight') : t('theme.toDark')"
          @click="toggle"
        >
          <svg
            v-if="theme === 'dark'"
            viewBox="0 0 24 24"
            class="h-4 w-4"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <circle cx="12" cy="12" r="4" />
            <path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41" />
          </svg>
          <svg
            v-else
            viewBox="0 0 24 24"
            class="h-4 w-4"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
          </svg>
        </button>
      </div>
    </div>
  </header>
</template>
