<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElButton, ElMessage } from 'element-plus'
  import CrudPage from './components/CrudPage.vue'
  import SongPickerDialog from './components/SongPickerDialog.vue'
  import SongListSongsDialog from './components/SongListSongsDialog.vue'
  import type { CrudApi, CrudColumn, CrudField, CrudOption } from './crud-types'
  import {
    createSongList,
    deleteSongList,
    getAppUserOptions,
    getSongListPage,
    updateSongList,
    uploadSongListCover,
    type SongList
  } from '@/api/music'

  const userOptions = ref<CrudOption[]>([{ label: '官方用户', value: 0 }])

  const api: CrudApi<SongList> = {
    page: getSongListPage,
    create: createSongList,
    update: updateSongList,
    remove: deleteSongList,
    upload: uploadSongListCover
  }

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    { prop: 'name', label: '歌单名称' },
    {
      prop: 'userId',
      label: '所属用户',
      width: 180,
      formatter: (row) =>
        userOptions.value.find((item) => item.value === row.userId)?.label ||
        String(row.userId ?? '-')
    },
    { prop: 'photo', label: '封面', type: 'image', width: 120 },
    { prop: 'collectCount', label: '收藏量', width: 90 },
    { prop: 'totalPlayCount', label: '总播放', width: 100 },
    {
      prop: 'isOfficial',
      label: '官方',
      width: 80,
      formatter: (row) => (row.isOfficial ? '是' : '否')
    },
    {
      prop: 'isPrivate',
      label: '私密',
      width: 80,
      formatter: (row) => (row.isPrivate ? '是' : '否')
    },
    { prop: 'isHot', label: '热门', width: 80, formatter: (row) => (row.isHot ? '是' : '否') },
    { prop: 'isPrefer', label: '推荐', width: 80, formatter: (row) => (row.isPrefer ? '是' : '否') },
    {
      prop: 'status',
      label: '状态',
      width: 80,
      formatter: (row) => (row.status === 1 ? '正常' : '下架')
    },
    { prop: 'createTime', label: '创建时间', width: 170 }
  ]

  const fields = computed<CrudField[]>(() => [
    { prop: 'name', label: '歌单名称', required: true },
    {
      prop: 'userId',
      label: '所属用户',
      type: 'select',
      required: true,
      filterable: true,
      options: userOptions.value
    },
    { prop: 'photo', label: '封面', type: 'image', tip: '建议使用正方形封面图片' },
    { prop: 'collectCount', label: '收藏量', type: 'number' },
    { prop: 'totalPlayCount', label: '总播放量', type: 'number' },
    { prop: 'isPrefer', label: '推荐', type: 'switch' },
    { prop: 'isHot', label: '热门', type: 'switch' },
    { prop: 'isOfficial', label: '官方歌单', type: 'switch' },
    { prop: 'isPrivate', label: '私密歌单', type: 'switch' },
    { prop: 'status', label: '正常状态', type: 'switch' }
  ])

  const defaultForm = {
    name: '',
    userId: 0,
    photo: '',
    collectCount: 0,
    totalPlayCount: 0,
    isPrefer: 0,
    isHot: 0,
    isOfficial: 1,
    isPrivate: 0,
    status: 1
  }

  const songPickerVisible = ref(false)
  const songEditorVisible = ref(false)
  const pickerList = ref<SongList | null>(null)

  const openSongPicker = (row: SongList) => {
    pickerList.value = row
    songPickerVisible.value = true
  }

  const openSongEditor = (row: SongList) => {
    pickerList.value = row
    songEditorVisible.value = true
  }

  const loadUserOptions = async () => {
    try {
      const res = await getAppUserOptions()
      userOptions.value = [
        { label: '官方用户', value: 0 },
        ...res.data.map((user) => ({
          label: `${user.nickname || user.username}（${user.username}）`,
          value: user.id
        }))
      ]
    } catch {
      userOptions.value = [{ label: '官方用户', value: 0 }]
      ElMessage.warning('用户列表加载失败，请刷新后重试')
    }
  }

  onMounted(loadUserOptions)
</script>

<template>
  <CrudPage
    title="歌单"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    search-placeholder="搜索歌单名称"
    :action-width="300"
  >
    <template #actions="{ row }">
      <ElButton link type="primary" @click="openSongPicker(row)">添加音乐</ElButton>
      <ElButton link type="primary" @click="openSongEditor(row)">编辑音乐</ElButton>
    </template>
  </CrudPage>

  <SongPickerDialog
    v-model="songPickerVisible"
    :song-list-id="pickerList?.id ?? 0"
    :song-list-name="pickerList?.name || ''"
  />

  <SongListSongsDialog
    v-model="songEditorVisible"
    :song-list-id="pickerList?.id ?? 0"
    :song-list-name="pickerList?.name || ''"
  />
</template>
