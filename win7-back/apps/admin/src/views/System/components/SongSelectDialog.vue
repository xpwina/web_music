<script setup lang="ts">
  import { computed, reactive, ref, watch } from 'vue'
  import {
    ElButton,
    ElDialog,
    ElInput,
    ElMessage,
    ElPagination,
    ElRadio,
    ElTable,
    ElTableColumn,
    ElTag
  } from 'element-plus'
  import { getSongDetail, getSongPage, type Song } from '@/api/music'
  import { resolveAssetUrl } from '@/request/backend'

  const props = defineProps({
    modelValue: {
      type: Boolean,
      required: true
    },
    selectedId: {
      type: Number,
      default: 0
    }
  })

  const emit = defineEmits<{
    (e: 'update:modelValue', value: boolean): void
    (e: 'confirm', song: Song): void
  }>()

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const loading = ref(false)
  const rows = ref<Song[]>([])
  const total = ref(0)
  const keyword = ref('')
  const page = reactive({
    current: 1,
    size: 10
  })
  const selected = ref<Song | null>(null)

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

  const loadSelected = async (id: number) => {
    if (!id) {
      selected.value = null
      return
    }
    try {
      const res = await getSongDetail(id)
      selected.value = res.data
    } catch {
      selected.value = null
    }
  }

  watch(
    () => props.modelValue,
    (value) => {
      if (!value) return
      keyword.value = ''
      page.current = 1
      selected.value = null
      void loadSelected(props.selectedId)
      void load()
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

  const selectRow = (row: Partial<Song>) => {
    selected.value = row as Song
  }

  const close = () => {
    visible.value = false
  }

  const submit = () => {
    if (!selected.value) {
      ElMessage.warning('请选择歌曲')
      return
    }
    emit('confirm', selected.value)
    visible.value = false
  }
</script>

<template>
  <ElDialog v-model="visible" title="选择歌曲" width="860px" destroy-on-close>
    <div class="song-select">
      <div class="song-select__toolbar">
        <ElInput
          v-model="keyword"
          placeholder="搜索歌曲名称、歌手"
          clearable
          class="song-select__keyword"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <ElButton type="primary" @click="handleSearch">查询</ElButton>
      </div>

      <ElTable
        v-loading="loading"
        :data="rows"
        border
        stripe
        row-key="id"
        height="420"
        @row-click="selectRow"
      >
        <ElTableColumn width="48">
          <template #default="{ row }">
            <ElRadio :model-value="selected?.id" :value="row.id" @change="selectRow(row)" />
          </template>
        </ElTableColumn>
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn label="封面" width="90">
          <template #default="{ row }">
            <img
              v-if="row.photo"
              :src="resolveAssetUrl(row.photo)"
              alt=""
              class="song-select__cover"
            />
            <span v-else>-</span>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="name" label="歌曲名称" min-width="180" show-overflow-tooltip />
        <ElTableColumn prop="author" label="歌手" min-width="140" show-overflow-tooltip />
        <ElTableColumn label="状态" width="100">
          <template #default="{ row }">
            <ElTag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '正常' : '下架' }}
            </ElTag>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="song-select__pagination">
        <span class="song-select__selected">
          {{ selected ? `已选：${selected.name}` : '未选择歌曲' }}
        </span>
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
      <ElButton type="primary" @click="submit">确定</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
  .song-select {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .song-select__toolbar {
    display: flex;
    gap: 10px;
  }

  .song-select__keyword {
    width: 260px;
  }

  .song-select__cover {
    display: block;
    width: 56px;
    height: 40px;
    object-fit: cover;
    border-radius: 4px;
  }

  .song-select__pagination {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .song-select__selected {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
</style>
