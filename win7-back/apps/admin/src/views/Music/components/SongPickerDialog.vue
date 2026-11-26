<script setup lang="ts">
  import { computed, reactive, ref, watch } from 'vue'
  import {
    ElButton,
    ElDialog,
    ElInput,
    ElMessage,
    ElPagination,
    ElTable,
    ElTableColumn,
    ElTag,
    type TableInstance
  } from 'element-plus'
  import {
    addSongsToSongList,
    getSongListSongIds,
    getSongPage,
    type Song
  } from '@/api/music'
  import { resolveAssetUrl } from '@/request/backend'

  const props = defineProps({
    modelValue: {
      type: Boolean,
      required: true
    },
    songListId: {
      type: Number,
      default: 0
    },
    songListName: {
      type: String,
      default: ''
    }
  })

  const emit = defineEmits<{
    (e: 'update:modelValue', value: boolean): void
    (e: 'success', added: number): void
  }>()

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const loading = ref(false)
  const submitting = ref(false)
  const rows = ref<Song[]>([])
  const total = ref(0)
  const keyword = ref('')
  const page = reactive({
    current: 1,
    size: 10
  })
  const selectedRows = ref<Song[]>([])
  const existingIds = ref<Set<number>>(new Set())
  const tableRef = ref<TableInstance>()

  const dialogTitle = computed(() =>
    props.songListName ? `添加音乐 - ${props.songListName}` : '添加音乐'
  )

  const isExisting = (row: Song) => row.id != null && existingIds.value.has(row.id)

  const canSelect = (row: Song) => !isExisting(row)

  const load = async () => {
    loading.value = true
    try {
      const res = await getSongPage({
        current: page.current,
        size: page.size,
        keyword: keyword.value.trim() || undefined
      })
      rows.value = res.data.records || []
      total.value = res.data.total || 0
    } catch {
      rows.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  const loadExistingIds = async () => {
    if (!props.songListId) {
      existingIds.value = new Set()
      return
    }
    try {
      const res = await getSongListSongIds(props.songListId)
      existingIds.value = new Set(res.data || [])
    } catch {
      existingIds.value = new Set()
    }
  }

  const reset = () => {
    keyword.value = ''
    page.current = 1
    page.size = 10
    selectedRows.value = []
    tableRef.value?.clearSelection()
  }

  watch(
    () => props.modelValue,
    async (value) => {
      if (!value) return
      reset()
      await Promise.all([loadExistingIds(), load()])
    }
  )

  const handleSearch = () => {
    page.current = 1
    void load()
  }

  const handleSizeChange = () => {
    page.current = 1
    void load()
  }

  const handleSelectionChange = (selection: Song[]) => {
    selectedRows.value = selection
  }

  const close = () => {
    visible.value = false
  }

  const submit = async () => {
    const ids = selectedRows.value
      .map((row) => row.id)
      .filter((id): id is number => typeof id === 'number')
    if (!ids.length) {
      ElMessage.warning('请先选择要添加的歌曲')
      return
    }

    submitting.value = true
    try {
      const res = await addSongsToSongList(props.songListId, ids)
      const added = res.data || 0
      ElMessage.success(added > 0 ? `已添加 ${added} 首歌曲` : '所选歌曲已在歌单中')
      emit('success', added)
      visible.value = false
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      submitting.value = false
    }
  }
</script>

<template>
  <ElDialog v-model="visible" :title="dialogTitle" width="860px" destroy-on-close>
    <div class="song-picker">
      <div class="song-picker__toolbar">
        <ElInput
          v-model="keyword"
          placeholder="搜索歌曲名称、歌手"
          clearable
          class="song-picker__keyword"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <ElButton type="primary" @click="handleSearch">查询</ElButton>
      </div>

      <ElTable
        ref="tableRef"
        v-loading="loading"
        :data="rows"
        border
        stripe
        row-key="id"
        height="420"
        @selection-change="handleSelectionChange"
      >
        <ElTableColumn type="selection" width="48" reserve-selection :selectable="canSelect" />
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn label="封面" width="90">
          <template #default="{ row }">
            <img
              v-if="row.photo"
              :src="resolveAssetUrl(row.photo)"
              alt=""
              class="song-picker__cover"
            />
            <span v-else>-</span>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="name" label="歌曲名称" min-width="180" show-overflow-tooltip />
        <ElTableColumn prop="author" label="歌手" min-width="140" show-overflow-tooltip />
        <ElTableColumn label="状态" width="110">
          <template #default="{ row }">
            <ElTag v-if="isExisting(row)" type="info" size="small">已在歌单</ElTag>
            <ElTag v-else :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '正常' : '下架' }}
            </ElTag>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="song-picker__pagination">
        <span class="song-picker__selected">已选 {{ selectedRows.length }} 首</span>
        <ElPagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="load"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <template #footer>
      <ElButton @click="close">取消</ElButton>
      <ElButton type="primary" :loading="submitting" @click="submit">添加</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
  .song-picker {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .song-picker__toolbar {
    display: flex;
    gap: 10px;
  }

  .song-picker__keyword {
    width: 260px;
  }

  .song-picker__cover {
    display: block;
    width: 56px;
    height: 40px;
    object-fit: cover;
    border-radius: 4px;
  }

  .song-picker__pagination {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .song-picker__selected {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
</style>
