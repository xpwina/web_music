<script setup lang="ts">
  import { useSiteStore } from '@/store/modules/site'

  const prefixCls = 'v-footer'

  const siteStore = useSiteStore()
</script>

<template>
  <div
    :class="prefixCls"
    class="text-center text-[var(--el-text-color-placeholder)] bg-[var(--app-content-bg-color)] h-[var(--app-footer-height)] leading-[var(--app-footer-height)] overflow-hidden"
  >
    Copyright ©2026 {{ siteStore.displayName }}
  </div>
</template>
