<script setup lang="ts">
  import CrudPage from './components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField } from './crud-types'
  import {
    createSongType,
    deleteSongType,
    getSongTypePage,
    updateSongType,
    type SongType
  } from '@/api/music'

  const api: CrudApi<SongType> = {
    page: getSongTypePage,
    create: createSongType,
    update: updateSongType,
    remove: deleteSongType
  }

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    { prop: 'name', label: '类型名称' },
    {
      prop: 'status',
      label: '状态',
      width: 90,
      formatter: (row) => (row.status === 1 ? '正常' : '禁用')
    },
    { prop: 'createTime', label: '创建时间', width: 180 }
  ]

  const fields: CrudField[] = [
    { prop: 'name', label: '类型名称', required: true },
    { prop: 'status', label: '正常状态', type: 'switch' }
  ]

  const defaultForm = {
    name: '',
    status: 1
  }
</script>

<template>
  <CrudPage
    title="歌曲类型"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    search-placeholder="搜索类型名称"
  />
</template>
