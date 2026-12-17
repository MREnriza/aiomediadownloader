<script setup>
import { computed, ref } from 'vue'
import Navbar from './components/Navbar.vue'
import PasteBar from './components/PasteBar.vue'
import MediaPreview from './components/MediaPreview.vue'
import QualityPicker from './components/QualityPicker.vue'
import QueuePanel from './components/QueuePanel.vue'
import PlatformHints from './components/PlatformHints.vue'
import LoadingPreview from './components/LoadingPreview.vue'
import { detectPlatform, normalizeUrl } from './platforms'
import { useDownload } from './composables/useDownload'
import { useI18n } from './i18n'

const { t } = useI18n()

const url = ref('')
// The textarea accepts one URL (preview flow) or many, one per line (batch flow).
const lines = computed(() =>
  url.value
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean),
)

const {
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
} = useDownload()

function onSubmit() {
  if (lines.value.length === 1) {
    fetchInfo(normalizeUrl(lines.value[0]))
  } else if (lines.value.length > 1) {
    clearPreview()
    enqueueMany(lines.value.map(normalizeUrl))
    url.value = ''
  }
}
</script>

<template>
  <div class="flex min-h-screen flex-col">
    <Navbar />

    <main class="mx-auto grid w-full max-w-6xl flex-1 gap-8 px-4 py-12 lg:grid-cols-[minmax(0,1fr)_320px]">
      <div class="mx-auto w-full max-w-3xl space-y-8">
        <section class="space-y-3 text-center">
          <h1 class="text-3xl font-bold tracking-tight text-strong md:text-5xl">
            {{ t('hero.title') }} <span class="text-accent">{{ t('hero.accent') }}</span>.
          </h1>
          <p class="text-muted">{{ t('hero.subtitle') }}</p>
        </section>

        <PasteBar v-model="url" :loading="loadingInfo" @submit="onSubmit" />

        <p
          v-if="infoError"
          class="whitespace-pre-line rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-600 dark:text-red-300"
        >
          {{ infoError }}
        </p>

        <LoadingPreview v-if="loadingInfo" />
        <template v-else>
          <MediaPreview v-if="info" :info="info" />
          <QualityPicker
            v-if="info && info.formats?.length"
            :formats="info.formats"
            :disabled="starting"
            @download="startFromPreview"
          />
        </template>

        <QueuePanel :queue="queue" @clear="clearFinished" />
      </div>

      <PlatformHints class="hidden self-start lg:sticky lg:top-24 lg:block" />
    </main>

    <footer class="py-6 text-center text-xs text-muted">{{ t('footer.legal') }}</footer>
  </div>
</template>
