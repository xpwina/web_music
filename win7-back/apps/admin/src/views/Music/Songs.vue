<script setup lang="ts">
  import { computed, onMounted, onUnmounted, ref } from 'vue'
  import {
    ElButton,
    ElDialog,
    ElForm,
    ElFormItem,
    ElMessage,
    ElMessageBox,
    ElOption,
    ElSelect
  } from 'element-plus'
  import CrudPage from './components/CrudPage.vue'
  import type { CrudApi, CrudColumn, CrudField, CrudOption } from './crud-types'
  import {
    batchDeleteSongs,
    batchUpdateSongType,
    cleanInvalidSongs,
    createSong,
    deleteSong,
    fetchSongArtist,
    fetchSongCover,
    fetchSongLyrics,
    getFetchMissingCoversStatus,
    getFetchMissingLyricsStatus,
    getLrcOptions,
    getSongPage,
    getSongTypeOptions,
    startFetchMissingCovers,
    startFetchMissingLyrics,
    updateSong,
    uploadSong,
    type Song,
    type SongMediaBatchStatus
  } from '@/api/music'

  const crudRef = ref<InstanceType<typeof CrudPage>>()
  const songTypeOptions = ref<CrudOption[]>([])
  const lrcOptions = ref<CrudOption[]>([])
  const uploading = ref(false)
  const uploadProgress = ref('')
  const fileInput = ref<HTMLInputElement>()
  const artistLoadingId = ref<number | null>(null)
  const lyricsLoadingId = ref<number | null>(null)
  const coverLoadingId = ref<number | null>(null)
  const batchTypeVisible = ref(false)
  const batchTypeId = ref<number | null>(null)
  const batchSaving = ref(false)
  const cleaningInvalid = ref(false)
  const lyricsTask = ref<SongMediaBatchStatus | null>(null)
  const coversTask = ref<SongMediaBatchStatus | null>(null)
  let lyricsTimer: number | null = null
  let coversTimer: number | null = null
  let batchTypeRows: any[] = []
  let batchTypeClear: (() => void) | null = null

  const api: CrudApi<Song> = {
    page: getSongPage,
    create: createSong,
    update: updateSong,
    remove: deleteSong
  }

  const columns: CrudColumn[] = [
    { prop: 'id', label: 'ID', width: 80 },
    { prop: 'name', label: '歌曲名称' },
    {
      prop: 'author',
      label: '歌手',
      width: 140,
      formatter: (row) => row.author || '未知'
    },
    {
      prop: 'typeId',
      label: '类型',
      width: 120,
      formatter: (row) =>
        songTypeOptions.value.find((item) => item.value === row.typeId)?.label || '-'
    },
    {
      prop: 'lrcId',
      label: '歌词',
      width: 160,
      formatter: (row) => {
        const option = lrcOptions.value.find((item) => item.value === row.lrcId)
        return option ? option.label : '-'
      }
    },
    { prop: 'playCount', label: '播放', width: 90 },
    { prop: 'collectCount', label: '收藏', width: 90 },
    {
      prop: 'photo',
      label: '封面',
      width: 90,
      formatter: (row) => (row.photo ? '已获取' : '-')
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
    { prop: 'name', label: '歌曲名称', required: true },
    { prop: 'author', label: '歌手' },
    { prop: 'typeId', label: '类型', type: 'select', options: songTypeOptions.value },
    { prop: 'lrcId', label: '歌词', type: 'select', options: lrcOptions.value },
    { prop: 'photo', label: '封面地址' },
    { prop: 'link', label: '音频地址' },
    { prop: 'playCount', label: '播放次数', type: 'number' },
    { prop: 'collectCount', label: '收藏数', type: 'number' },
    { prop: 'isPrefer', label: '推荐', type: 'switch' },
    { prop: 'isHot', label: '热门', type: 'switch' },
    { prop: 'canDownload', label: '可下载', type: 'switch' },
    { prop: 'status', label: '正常状态', type: 'switch' }
  ])

  const defaultForm = {
    name: '',
    author: '',
    typeId: null,
    lrcId: null,
    photo: '',
    link: '',
    playCount: 0,
    collectCount: 0,
    isPrefer: 0,
    isHot: 0,
    canDownload: 0,
    status: 1
  }

  const loadOptions = async () => {
    try {
      const [types, lrcs] = await Promise.all([getSongTypeOptions(), getLrcOptions()])
      songTypeOptions.value = types.data.map((item) => ({
        label: item.name,
        value: item.id as number
      }))
      lrcOptions.value = lrcs.data.map((item) => ({
        label: item.path,
        value: item.id as number
      }))
    } catch {
      songTypeOptions.value = []
      lrcOptions.value = []
    }
  }

  const triggerUpload = () => {
    fileInput.value?.click()
  }

  const handleSongFileChange = async (event: Event) => {
    const input = event.target as HTMLInputElement
    const files = Array.from(input.files || [])
    if (!files.length) return

    const validFiles: File[] = []
    files.forEach((file) => {
      if (file.size > 50 * 1024 * 1024) {
        ElMessage.error(`${file.name} 超过 50MB，已跳过`)
      } else {
        validFiles.push(file)
      }
    })
    if (!validFiles.length) {
      input.value = ''
      return
    }

    uploading.value = true
    const uploaded: Song[] = []
    const failed: string[] = []
    try {
      for (let index = 0; index < validFiles.length; index++) {
        const file = validFiles[index]
        uploadProgress.value = `${index + 1}/${validFiles.length}`
        try {
          const res = await uploadSong(file)
          uploaded.push(res.data)
        } catch {
          failed.push(file.name)
        }
      }
      await crudRef.value?.reload()
      await loadOptions()
      if (validFiles.length === 1 && uploaded.length === 1) {
        ElMessage.success(
          `上传成功：${uploaded[0].name} - ${uploaded[0].author || '未知'}，信息将在后台补全`
        )
      } else if (failed.length) {
        ElMessage.warning(`成功 ${uploaded.length} 首，失败 ${failed.length} 首`)
      } else {
        ElMessage.success(`批量上传完成，共 ${uploaded.length} 首，歌曲信息将在后台补全`)
      }
    } finally {
      uploading.value = false
      uploadProgress.value = ''
      input.value = ''
    }
  }

  const handleFetchArtist = async (row: any) => {
    if (row.id == null) return
    artistLoadingId.value = row.id
    try {
      const res = await fetchSongArtist(row.id)
      if (res.data.author) {
        ElMessage.success(`歌手获取成功：${res.data.author}（来源：${res.data.source}）`)
      } else {
        ElMessage.warning('未找到歌手信息，已显示为未知')
      }
      await crudRef.value?.reload()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      artistLoadingId.value = null
    }
  }

  const handleFetchLyrics = async (row: any) => {
    if (row.id == null) return
    lyricsLoadingId.value = row.id
    try {
      const res = await fetchSongLyrics(row.id)
      ElMessage.success(`歌词获取成功（来源：${res.data.source}）`)
      await crudRef.value?.reload()
      await loadOptions()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      lyricsLoadingId.value = null
    }
  }

  const handleFetchCover = async (row: any) => {
    if (row.id == null) return
    coverLoadingId.value = row.id
    try {
      const res = await fetchSongCover(row.id)
      ElMessage.success(`封面获取成功（来源：${res.data.source}）`)
      await crudRef.value?.reload()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      coverLoadingId.value = null
    }
  }

  const handleBatchDelete = async (rows: any[], clear: () => void) => {
    if (!rows.length) return
    try {
      await ElMessageBox.confirm(`确定删除选中的 ${rows.length} 首歌曲吗？`, '批量删除', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }
    const ids = rows.map((row) => row.id).filter((id): id is number => id != null)
    if (!ids.length) return
    try {
      const res = await batchDeleteSongs(ids)
      ElMessage.success(`已删除 ${res.data} 首歌曲`)
      clear()
      await crudRef.value?.reload()
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const handleCleanInvalid = async () => {
    try {
      const preview = await cleanInvalidSongs(true)
      const count = preview.data || 0
      if (!count) {
        ElMessage.success('没有需要清理的乱码歌曲')
        return
      }
      await ElMessageBox.confirm(
        `检测到 ${count} 首名称不是中文或英文的歌曲（乱码歌曲），删除后不可恢复，是否继续？`,
        '清理乱码歌曲',
        {
          type: 'warning',
          confirmButtonText: '删除',
          cancelButtonText: '取消'
        }
      )
    } catch {
      return
    }
    cleaningInvalid.value = true
    try {
      const res = await cleanInvalidSongs(false)
      ElMessage.success(`已删除 ${res.data} 首乱码歌曲`)
      await crudRef.value?.reload()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      cleaningInvalid.value = false
    }
  }

  const openBatchType = (rows: any[], clear: () => void) => {
    if (!rows.length) return
    batchTypeRows = rows
    batchTypeClear = clear
    batchTypeId.value = null
    batchTypeVisible.value = true
  }

  const submitBatchType = async () => {
    const ids = batchTypeRows.map((row) => row.id).filter((id): id is number => id != null)
    if (!ids.length) return
    const typeId = typeof batchTypeId.value === 'number' ? batchTypeId.value : null
    batchSaving.value = true
    try {
      const res = await batchUpdateSongType(ids, typeId)
      ElMessage.success(`已更新 ${res.data} 首歌曲类型`)
      batchTypeVisible.value = false
      batchTypeClear?.()
      batchTypeClear = null
      batchTypeRows = []
      await crudRef.value?.reload()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      batchSaving.value = false
    }
  }

  const stopLyricsPolling = () => {
    if (lyricsTimer != null) {
      window.clearInterval(lyricsTimer)
      lyricsTimer = null
    }
  }

  const stopCoversPolling = () => {
    if (coversTimer != null) {
      window.clearInterval(coversTimer)
      coversTimer = null
    }
  }

  const pollLyricsStatus = () => {
    if (lyricsTimer != null) return
    lyricsTimer = window.setInterval(async () => {
      try {
        const res = await getFetchMissingLyricsStatus()
        lyricsTask.value = res.data
        if (!res.data.running) {
          stopLyricsPolling()
          ElMessage.success(
            `歌词获取完成：成功 ${res.data.success} 首，失败 ${res.data.failed} 首`
          )
          await crudRef.value?.reload()
          await loadOptions()
        }
      } catch {
        stopLyricsPolling()
      }
    }, 2000)
  }

  const pollCoversStatus = () => {
    if (coversTimer != null) return
    coversTimer = window.setInterval(async () => {
      try {
        const res = await getFetchMissingCoversStatus()
        coversTask.value = res.data
        if (!res.data.running) {
          stopCoversPolling()
          ElMessage.success(
            `封面获取完成：成功 ${res.data.success} 首，失败 ${res.data.failed} 首`
          )
          await crudRef.value?.reload()
        }
      } catch {
        stopCoversPolling()
      }
    }, 2000)
  }

  const handleFetchMissingLyrics = async () => {
    if (lyricsTask.value?.running) return
    try {
      const res = await startFetchMissingLyrics()
      lyricsTask.value = res.data
      if (!res.data.running) {
        ElMessage.success('没有缺少歌词的歌曲')
        return
      }
      ElMessage.success(`开始获取歌词，共 ${res.data.total} 首`)
      pollLyricsStatus()
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const handleFetchMissingCovers = async () => {
    if (coversTask.value?.running) return
    try {
      const res = await startFetchMissingCovers()
      coversTask.value = res.data
      if (!res.data.running) {
        ElMessage.success('没有缺少封面的歌曲')
        return
      }
      ElMessage.success(`开始获取封面，共 ${res.data.total} 首`)
      pollCoversStatus()
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const loadTaskStatus = async () => {
    try {
      const [lyrics, covers] = await Promise.all([
        getFetchMissingLyricsStatus(),
        getFetchMissingCoversStatus()
      ])
      lyricsTask.value = lyrics.data
      coversTask.value = covers.data
      if (lyrics.data.running) pollLyricsStatus()
      if (covers.data.running) pollCoversStatus()
    } catch {
      // 状态检查失败时忽略
    }
  }

  onMounted(async () => {
    await loadOptions()
    await loadTaskStatus()
  })

  onUnmounted(() => {
    stopLyricsPolling()
    stopCoversPolling()
  })
</script>

<template>
  <CrudPage
    ref="crudRef"
    title="歌曲"
    :api="api"
    :columns="columns"
    :fields="fields"
    :default-form="defaultForm"
    :action-width="300"
    selectable
    search-placeholder="搜索歌曲名或歌手"
  >
    <template #bulk-actions="{ rows, clear }">
      <ElButton type="danger" @click="handleBatchDelete(rows, clear)">批量删除</ElButton>
      <ElButton type="primary" @click="openBatchType(rows, clear)">批量设置类型</ElButton>
    </template>
    <template #header-actions>
      <ElButton type="danger" plain :loading="cleaningInvalid" @click="handleCleanInvalid">
        清理乱码歌曲
      </ElButton>
      <ElButton
        type="warning"
        plain
        :loading="lyricsTask?.running"
        @click="handleFetchMissingLyrics"
      >
        {{
          lyricsTask?.running
            ? `获取歌词 ${lyricsTask.processed}/${lyricsTask.total}`
            : '一键获取歌词'
        }}
      </ElButton>
      <ElButton
        type="success"
        plain
        :loading="coversTask?.running"
        @click="handleFetchMissingCovers"
      >
        {{
          coversTask?.running
            ? `获取封面 ${coversTask.processed}/${coversTask.total}`
            : '一键获取封面'
        }}
      </ElButton>
      <ElButton type="primary" :loading="uploading" @click="triggerUpload">
        {{ uploading && uploadProgress ? `上传中 ${uploadProgress}` : '上传音乐' }}
      </ElButton>
      <input
        ref="fileInput"
        type="file"
        class="song-upload-input"
        accept=".mp3,.flac,.m4a,.wav,.ogg,audio/*"
        multiple
        @change="handleSongFileChange"
      />
    </template>
    <template #actions="{ row }">
      <ElButton
        link
        type="warning"
        :loading="artistLoadingId === row.id"
        @click="handleFetchArtist(row)"
      >
        歌手
      </ElButton>
      <ElButton
        link
        type="primary"
        :loading="lyricsLoadingId === row.id"
        @click="handleFetchLyrics(row)"
      >
        歌词
      </ElButton>
      <ElButton
        link
        type="success"
        :loading="coverLoadingId === row.id"
        @click="handleFetchCover(row)"
      >
        封面
      </ElButton>
    </template>
  </CrudPage>

  <ElDialog v-model="batchTypeVisible" title="批量设置类型" width="420px" destroy-on-close>
    <ElForm label-width="90px">
      <ElFormItem label="歌曲类型">
        <ElSelect
          v-model="batchTypeId"
          clearable
          placeholder="请选择类型"
          class="batch-type-select"
        >
          <ElOption
            v-for="option in songTypeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </ElSelect>
      </ElFormItem>
    </ElForm>
    <div class="batch-type-tip">不选择类型时，会清空所选歌曲的类型。</div>
    <template #footer>
      <ElButton @click="batchTypeVisible = false">取消</ElButton>
      <ElButton type="primary" :loading="batchSaving" @click="submitBatchType">确定</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
  .song-upload-input {
    display: none;
  }

  .batch-type-select {
    width: 100%;
  }

  .batch-type-tip {
    padding-left: 90px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
</style>
