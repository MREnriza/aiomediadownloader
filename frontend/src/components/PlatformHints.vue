<script setup>
import { PLATFORMS } from '../platforms'
import { useI18n } from '../i18n'

const { t } = useI18n()
</script>

<!-- Sidebar listing every supported platform with its logo and example URL
     shapes, so users know what a recognised link looks like. -->
<template>
  <aside class="rounded-2xl border border-line bg-card p-4">
    <h2 class="text-xs uppercase tracking-wider text-muted">{{ t('hints.title') }}</h2>
    <ul class="hints-scroll mt-3 max-h-[calc(100vh-12rem)] space-y-3 overflow-y-auto pr-1">
      <li v-for="platform in PLATFORMS" :key="platform.key" class="flex gap-3">
        <span class="logo-icon mt-0.5 shrink-0 text-muted" v-html="platform.svg"></span>
        <div class="min-w-0">
          <p class="text-sm font-medium text-strong">{{ platform.name }}</p>
          <p
            v-for="example in platform.examples"
            :key="example"
            class="truncate font-mono text-xs text-muted"
            :title="example"
          >
            {{ example }}
          </p>
        </div>
      </li>
    </ul>
  </aside>
</template>
