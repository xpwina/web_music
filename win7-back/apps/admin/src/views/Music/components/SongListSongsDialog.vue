<script setup lang="ts">
  import { computed, ref, watch } from 'vue'
  import {
    ElButton,
    ElDialog,
    ElMessage,
    ElMessageBox,
    ElTable,
    ElTableColumn,
    ElTag,
    type TableInstance
  } from 'element-plus'
  import {
    getSongListSongs,
    removeSongListSongs,
    sortSongListSongs,
    type Song
  } from '@/api/music'
  import { useAppStore } from '@/store/modules/app'
  import { resolveAssetUrl } from '@/request/backend'

  const appStore = useAppStore()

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
  }>()

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const dialogTitle = computed(() =>
    props.songListName ? `编辑音乐 - ${props.songListName}` : '编辑音乐'
  )

  const loading = ref(false)
  const sorting = ref(false)
  const deleting = ref(false)
  const rows = ref<Song[]>([])
  const selectedRows = ref<Song[]>([])
  const tableRef = ref<TableInstance>()

  const load = async () => {
    loading.value = true
    try {
      const res = await getSongListSongs(props.songListId)
      rows.value = res.data || []
    } catch {
      rows.value = []
    } finally {
      loading.value = false
    }
  }

  watch(
    () => props.modelValue,
    (value) => {
      if (!value) return
      selectedRows.value = []
      void load()
    }
  )

  const handleSelectionChange = (selection: Song[]) => {
    selectedRows.value = selection
  }

  const persistSort = async () => {
    const ids = rows.value
      .map((row) => row.id)
      .filter((id): id is number => typeof id === 'number')
    sorting.value = true
    try {
      await sortSongListSongs(props.songListId, ids)
    } catch {
      await load()
    } finally {
      sorting.value = false
    }
  }

  const move = async (index: number, offset: number) => {
    const target = index + offset
    if (sorting.value || target < 0 || target >= rows.value.length) return
    const list = [...rows.value]
    const current = list[index]
    list[index] = list[target]
    list[target] = current
    rows.value = list
    await persistSort()
  }

  const deleteSongs = async (ids: number[]) => {
    if (!ids.length) return
    try {
      await ElMessageBox.confirm(`确定从歌单中移除选中的 ${ids.length} 首歌曲吗？`, '提示', {
        type: 'warning',
        confirmButtonText: '移除',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }

    deleting.value = true
    try {
      await removeSongListSongs(props.songListId, ids)
      ElMessage.success('移除成功')
      selectedRows.value = []
      tableRef.value?.clearSelection()
      await load()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      deleting.value = false
    }
  }

  const removeOne = (row: Song) => {
    if (row.id == null) return
    void deleteSongs([row.id])
  }

  const removeSelected = () => {
    const ids = selectedRows.value
      .map((row) => row.id)
      .filter((id): id is number => typeof id === 'number')
    if (!ids.length) {
      ElMessage.warning('请先选择要移除的歌曲')
      return
    }
    void deleteSongs(ids)
  }
</script>

<template>
  <ElDialog v-model="visible" :title="dialogTitle" width="900px" destroy-on-close>
    <div class="song-list-editor">
      <div class="song-list-editor__toolbar">
        <span class="song-list-editor__count">共 {{ rows.length }} 首</span>
        <ElButton
          type="danger"
          plain
          :disabled="!selectedRows.length"
          :loading="deleting"
          @click="removeSelected"
        >
          批量移除{{ selectedRows.length ? `（${selectedRows.length}）` : '' }}
        </ElButton>
      </div>

      <ElTable
        ref="tableRef"
        v-loading="loading"
        :data="rows"
        border
        stripe
        row-key="id"
        max-height="480"
        @selection-change="handleSelectionChange"
      >
        <ElTableColumn type="selection" width="48" />
        <ElTableColumn type="index" label="序号" width="70" />
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn label="封面" width="90">
          <template #default="{ row }">
            <img
              v-if="row.photo"
              :src="resolveAssetUrl(row.photo)"
              alt=""
              class="song-list-editor__cover"
            />
            <span v-else>-</span>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="name" label="歌曲名称" min-width="180" show-overflow-tooltip />
        <ElTableColumn prop="author" label="歌手" min-width="130" show-overflow-tooltip />
        <ElTableColumn label="状态" width="90">
          <template #default="{ row }">
            <ElTag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '正常' : '下架' }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="200" :fixed="appStore.mobile ? false : 'right'">
          <template #default="{ row, $index }">
            <ElButton
              link
              type="primary"
              :disabled="sorting || $index === 0"
              @click="move($index, -1)"
            >
              上移
            </ElButton>
            <ElButton
              link
              type="primary"
              :disabled="sorting || $index === rows.length - 1"
              @click="move($index, 1)"
            >
              下移
            </ElButton>
            <ElButton link type="danger" @click="removeOne(row)">移除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <p class="song-list-editor__tip">上移/下移后会自动保存排序</p>
    </div>

    <template #footer>
      <ElButton @click="visible = false">关闭</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
  .song-list-editor {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .song-list-editor__toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .song-list-editor__count {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .song-list-editor__cover {
    display: block;
    width: 56px;
    height: 40px;
    object-fit: cover;
    border-radius: 4px;
  }

  .song-list-editor__tip {
    margin: 0;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
</style>
