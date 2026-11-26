<script setup lang="ts">
  import CrudPage from './components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField } from './crud-types'
  import {
    createHotSearch,
    deleteHotSearch,
    getHotSearchPage,
    updateHotSearch,
    type HotSearch
  } from '@/api/music'

  const api: CrudApi<HotSearch> = {
    page: getHotSearchPage,
    create: createHotSearch,
    update: updateHotSearch,
    remove: deleteHotSearch
  }

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    { prop: 'keyword', label: '搜索关键词' },
    {
      prop: 'type',
      label: '模式',
      width: 100,
      formatter: (row) => (row.type === 1 ? '推荐' : '普通')
    },
    { prop: 'sort', label: '排序', width: 90 },
    {
      prop: 'status',
      label: '状态',
      width: 90,
      formatter: (row) => (row.status === 1 ? '正常' : '禁用')
    },
    { prop: 'createTime', label: '创建时间', width: 180 }
  ]

  const fields: CrudField[] = [
    { prop: 'keyword', label: '搜索关键词', required: true },
    {
      prop: 'type',
      label: '模式',
      type: 'select',
      required: true,
      options: [
        { label: '普通', value: 0 },
        { label: '推荐', value: 1 }
      ]
    },
    { prop: 'sort', label: '排序', type: 'number', min: 0 },
    { prop: 'status', label: '正常状态', type: 'switch' }
  ]

  const defaultForm = {
    keyword: '',
    type: 0,
    sort: 0,
    status: 1
  }
</script>

<template>
  <CrudPage
    title="热搜"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    search-placeholder="搜索热搜关键词"
  />
</template>
