<script setup lang="ts">
  import CrudPage from '@/views/Music/components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField } from '@/views/Music/crud-types'
  import {
    createHelpContent,
    deleteHelpContent,
    getHelpContentPage,
    updateHelpContent,
    type HelpContent
  } from '@/api/system'

  const api: CrudApi<HelpContent> = {
    page: getHelpContentPage,
    create: createHelpContent,
    update: updateHelpContent,
    remove: deleteHelpContent
  }

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    { prop: 'content', label: '帮助内容' },
    {
      prop: 'status',
      label: '状态',
      width: 90,
      formatter: (row) => (row.status === 1 ? '启用' : '禁用')
    },
    { prop: 'createTime', label: '创建时间', width: 170 },
    { prop: 'updateTime', label: '更新时间', width: 170 }
  ]

  const fields: CrudField[] = [
    {
      prop: 'content',
      label: '帮助内容',
      type: 'textarea',
      required: true,
      placeholder: '请输入帮助内容'
    },
    { prop: 'status', label: '启用状态', type: 'switch' }
  ]

  const defaultForm = {
    content: '',
    status: 1
  }
</script>

<template>
  <CrudPage
    title="帮助内容"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    search-placeholder="搜索帮助内容"
  />
</template>
