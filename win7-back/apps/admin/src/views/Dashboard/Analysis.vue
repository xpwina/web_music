<script setup lang="ts">
  import PanelGroup from './components/PanelGroup.vue'
  import { ElRow, ElCol, ElCard, ElSkeleton } from 'element-plus'
  import { computed, onMounted, ref } from 'vue'
  import Echart from '@/components/Echart/index.vue'
  import { createPieOptions, createBarOptions, createLineOptions } from './echarts-data'
  import { getDashboardStatsApi } from '@/api/dashboard/analysis'
  import type { DashboardStats } from '@/api/dashboard/analysis/types'

  const loading = ref(true)
  const stats = ref<DashboardStats | null>(null)

  const pieOption = computed(() => createPieOptions(stats.value?.songTypeDistribution || []))
  const barOption = computed(() => createBarOptions(stats.value?.weeklyPlays || []))
  const lineOption = computed(() => createLineOptions(stats.value?.trend || []))

  const loadStats = async () => {
    loading.value = true
    try {
      const res = await getDashboardStatsApi()
      stats.value = res.data
    } catch {
      stats.value = null
    } finally {
      loading.value = false
    }
  }

  onMounted(loadStats)
</script>

<template>
  <PanelGroup :stats="stats" :loading="loading" />
  <ElRow :gutter="20" justify="space-between">
    <ElCol :xl="10" :lg="10" :md="24" :sm="24" :xs="24">
      <ElCard shadow="hover" class="mb-20px">
        <ElSkeleton :loading="loading" animated>
          <Echart :option="pieOption" :height="300" />
        </ElSkeleton>
      </ElCard>
    </ElCol>
    <ElCol :xl="14" :lg="14" :md="24" :sm="24" :xs="24">
      <ElCard shadow="hover" class="mb-20px">
        <ElSkeleton :loading="loading" animated>
          <Echart :option="barOption" :height="300" />
        </ElSkeleton>
      </ElCard>
    </ElCol>
    <ElCol :span="24">
      <ElCard shadow="hover" class="mb-20px">
        <ElSkeleton :loading="loading" animated :rows="4">
          <Echart :option="lineOption" :height="350" />
        </ElSkeleton>
      </ElCard>
    </ElCol>
  </ElRow>
</template>
