<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import CrudPage from './components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField } from './crud-types'
  import {
    createLrc,
    deleteLrc,
    getLrcPage,
    getLrcSongNames,
    updateLrc,
    type Lrc
  } from '@/api/music'

  const api: CrudApi<Lrc> = {
    page: getLrcPage,
    create: createLrc,
    update: updateLrc,
    remove: deleteLrc
  }

  const songNames = ref<Record<string, string>>({})

  const columns = computed<CrudColumn[]>(() => [
    { prop: 'id', label: 'ID', width: 80 },
    {
      prop: 'songName',
      label: '歌曲名称',
      formatter: (row) => songNames.value[String(row.id)] || '-'
    },
    { prop: 'path', label: '歌词路径' },
    {
      prop: 'status',
      label: '状态',
      width: 90,
      formatter: (row) => (row.status === 1 ? '正常' : '禁用')
    },
    { prop: 'createTime', label: '创建时间', width: 180 }
  ])

  const fields: CrudField[] = [
    { prop: 'path', label: '歌词路径', required: true, placeholder: '例如 /lrc/晴天.lrc' },
    { prop: 'status', label: '正常状态', type: 'switch' }
  ]

  const defaultForm = {
    path: '',
    status: 1
  }

  const loadSongNames = async () => {
    try {
      const res = await getLrcSongNames()
      songNames.value = res.data || {}
    } catch {
      songNames.value = {}
    }
  }

  onMounted(loadSongNames)
</script>

<template>
  <CrudPage
    title="歌词"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    search-placeholder="搜索歌词路径"
  />
</template>
