<script setup lang="ts">
  import { onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import CrudPage from '@/views/Music/components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField, CrudOption } from '@/views/Music/crud-types'
  import { getAppUserOptions } from '@/api/music'
  import {
    deleteFeedback,
    getFeedbackPage,
    updateFeedback,
    type UserFeedback
  } from '@/api/system'

  const api: CrudApi<UserFeedback> = {
    page: getFeedbackPage,
    update: updateFeedback,
    remove: deleteFeedback
  }

  const userOptions = ref<CrudOption[]>([])

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    {
      prop: 'userId',
      label: '反馈用户',
      width: 180,
      formatter: (row) =>
        userOptions.value.find((item) => item.value === row.userId)?.label ||
        String(row.userId ?? '-')
    },
    { prop: 'content', label: '反馈内容' },
    { prop: 'contact', label: '联系方式', width: 160 },
    {
      prop: 'status',
      label: '处理状态',
      width: 100,
      formatter: (row) => (row.status === 1 ? '已处理' : '待处理')
    },
    { prop: 'createTime', label: '提交时间', width: 170 }
  ]

  const fields: CrudField[] = [
    {
      prop: 'status',
      label: '处理状态',
      type: 'select',
      required: true,
      options: [
        { label: '待处理', value: 0 },
        { label: '已处理', value: 1 }
      ]
    }
  ]

  const statusOptions: CrudOption[] = [
    { label: '待处理', value: 0 },
    { label: '已处理', value: 1 }
  ]

  const defaultForm = {
    status: 0
  }

  const loadUserOptions = async () => {
    try {
      const res = await getAppUserOptions()
      userOptions.value = res.data.map((user) => ({
        label: `${user.nickname || user.username}（${user.username}）`,
        value: user.id
      }))
    } catch {
      userOptions.value = []
      ElMessage.warning('用户列表加载失败，将仅显示用户 ID')
    }
  }

  onMounted(loadUserOptions)
</script>

<template>
  <CrudPage
    title="用户反馈"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    :status-options="statusOptions"
    search-placeholder="搜索反馈内容或联系方式"
  />
</template>
