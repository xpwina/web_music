<script setup lang="ts">
  import { nextTick, onMounted, reactive, ref } from 'vue'
  import {
    ElButton,
    ElCard,
    ElDialog,
    ElForm,
    ElFormItem,
    ElInput,
    ElMessage,
    ElMessageBox,
    ElOption,
    ElPagination,
    ElRadio,
    ElRadioGroup,
    ElSelect,
    ElSwitch,
    ElTable,
    ElTableColumn,
    ElTag,
    type FormInstance
  } from 'element-plus'
  import {
    createBanner,
    deleteBanner,
    getBannerPage,
    updateBanner,
    uploadBannerImage,
    type Banner
  } from '@/api/banner'
  import { getSongDetail, getSongListDetail, type Song, type SongList } from '@/api/music'
  import { useAppStore } from '@/store/modules/app'
  import { resolveAssetUrl } from '@/request/backend'
  import SongSelectDialog from './components/SongSelectDialog.vue'
  import SongListSelectDialog from './components/SongListSelectDialog.vue'

  type LinkMode = 'song' | 'songList' | 'custom'

  interface ParsedLink {
    mode: LinkMode
    songId?: number
    songListId?: number
    title?: string
  }

  const appStore = useAppStore()
  const loading = ref(false)
  const saving = ref(false)
  const uploadingImage = ref(false)
  const rows = ref<Banner[]>([])
  const total = ref(0)
  const keyword = ref('')
  const statusFilter = ref<number | string>('')
  const page = reactive({
    current: 1,
    size: 10
  })

  const dialogVisible = ref(false)
  const editingId = ref<number | null>(null)
  const formRef = ref<FormInstance>()
  const songPickerVisible = ref(false)
  const songListPickerVisible = ref(false)

  const form = reactive({
    image: '',
    status: 1,
    mode: 'song' as LinkMode,
    songId: null as number | null,
    songName: '',
    songListId: null as number | null,
    songListName: '',
    title: '',
    customLink: ''
  })

  const rules = {
    image: [{ required: true, message: '请上传轮播图片', trigger: 'change' }]
  }

  const resetForm = () => {
    form.image = ''
    form.status = 1
    form.mode = 'song'
    form.songId = null
    form.songName = ''
    form.songListId = null
    form.songListName = ''
    form.title = ''
    form.customLink = ''
    nextTick(() => formRef.value?.clearValidate())
  }

  const load = async () => {
    loading.value = true
    try {
      const res = await getBannerPage({
        current: page.current,
        size: page.size,
        keyword: keyword.value.trim() || undefined,
        status: statusFilter.value === '' ? undefined : Number(statusFilter.value)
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

  const handleSearch = () => {
    page.current = 1
    void load()
  }

  const handleReset = () => {
    keyword.value = ''
    statusFilter.value = ''
    page.current = 1
    void load()
  }

  const handleSizeChange = () => {
    page.current = 1
    void load()
  }

  const parseLink = (link?: string | null): ParsedLink => {
    const value = (link || '').trim()
    const songMatch = value.match(/^\/pages\/music\/player\?musicId=(\d+)/)
    if (songMatch) {
      return { mode: 'song', songId: Number(songMatch[1]) }
    }
    if (value.startsWith('/pages/music/musicPage?')) {
      const params = new URLSearchParams(value.split('?')[1] || '')
      const songListId = Number(params.get('musicGroupId'))
      if (params.get('type') === 'from_music_group' && songListId) {
        return { mode: 'songList', songListId, title: params.get('title') || '' }
      }
    }
    return { mode: 'custom' }
  }

  const linkModeLabel = (link?: string | null) => {
    if (!link) return '-'
    const mode = parseLink(link).mode
    if (mode === 'song') return '歌曲'
    if (mode === 'songList') return '歌单'
    return '自定义'
  }

  const linkModeTagType = (link?: string | null): 'success' | 'warning' | 'info' => {
    const mode = parseLink(link).mode
    if (mode === 'song') return 'success'
    if (mode === 'songList') return 'warning'
    return 'info'
  }

  const formatSongName = (song: Pick<Song, 'name' | 'author'>) =>
    song.author ? `${song.name} - ${song.author}` : song.name

  const loadSongName = async (id: number) => {
    try {
      const res = await getSongDetail(id)
      if (form.mode === 'song' && form.songId === id) {
        form.songName = formatSongName(res.data)
      }
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const loadSongListName = async (id: number) => {
    try {
      const res = await getSongListDetail(id)
      if (form.mode === 'songList' && form.songListId === id) {
        form.songListName = res.data.name
      }
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const openCreate = () => {
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }

  const openEdit = (row: Partial<Banner>) => {
    editingId.value = row.id ?? null
    resetForm()
    form.image = row.image || ''
    form.status = row.status === 0 ? 0 : 1

    const parsed = parseLink(row.link)
    if (parsed.mode === 'song' && parsed.songId) {
      form.mode = 'song'
      form.songId = parsed.songId
      form.songName = `歌曲 #${parsed.songId}`
      void loadSongName(parsed.songId)
    } else if (parsed.mode === 'songList' && parsed.songListId) {
      form.mode = 'songList'
      form.songListId = parsed.songListId
      form.songListName = `歌单 #${parsed.songListId}`
      form.title = parsed.title || ''
      void loadSongListName(parsed.songListId)
    } else {
      form.mode = 'custom'
      form.customLink = (row.link || '').trim()
    }

    dialogVisible.value = true
  }

  const handleSongSelected = (song: Song) => {
    form.songId = song.id ?? null
    form.songName = formatSongName(song)
  }

  const clearSong = () => {
    form.songId = null
    form.songName = ''
  }

  const handleSongListSelected = (songList: SongList) => {
    form.songListId = songList.id ?? null
    form.songListName = songList.name
    if (!form.title.trim()) {
      form.title = songList.name
    }
  }

  const clearSongList = () => {
    form.songListId = null
    form.songListName = ''
  }

  const buildLink = (): string | null => {
    if (form.mode === 'song') {
      if (!form.songId) {
        return ''
      }
      return `/pages/music/player?musicId=${form.songId}`
    }

    if (form.mode === 'songList') {
      if (!form.songListId) {
        return ''
      }
      const title = form.title.trim() || form.songListName.trim()
      const titleParam = title ? `&title=${encodeURIComponent(title)}` : ''
      return `/pages/music/musicPage?type=from_music_group&musicGroupId=${form.songListId}${titleParam}`
    }

    const link = form.customLink.trim()
    if (!link) {
      return ''
    }
    if (!/^(https?:\/\/|\/pages\/)/i.test(link)) {
      ElMessage.warning('链接需以 http://、https:// 或 /pages/ 开头')
      return null
    }
    return link
  }

  const submit = async () => {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return

    const link = buildLink()
    if (link === null) return

    const payload: Banner = {
      image: form.image,
      link: link || null,
      status: form.status
    }

    saving.value = true
    try {
      if (editingId.value == null) {
        await createBanner(payload)
      } else {
        await updateBanner(editingId.value, payload)
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await load()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      saving.value = false
    }
  }

  const handleDelete = async (row: Partial<Banner>) => {
    try {
      await ElMessageBox.confirm('确定删除这张轮播图吗？', '提示', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }

    if (row.id == null) return

    try {
      await deleteBanner(row.id)
      ElMessage.success('删除成功')
      if (rows.value.length === 1 && page.current > 1) {
        page.current -= 1
      }
      await load()
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const handleImageChange = async (event: Event) => {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    if (!file || uploadingImage.value) return
    if (!file.type.startsWith('image/')) {
      ElMessage.error('只能上传图片文件')
      input.value = ''
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      ElMessage.error('图片大小不能超过 5MB')
      input.value = ''
      return
    }

    uploadingImage.value = true
    try {
      const res = await uploadBannerImage(file)
      form.image = res.data
      ElMessage.success('图片上传成功')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      uploadingImage.value = false
      input.value = ''
    }
  }

  onMounted(load)
</script>

<template>
  <div class="banner-page">
    <ElCard shadow="never">
      <template #header>
        <div class="banner-header">
          <div>
            <span class="banner-title">轮播图管理</span>
            <span class="banner-total">共 {{ total }} 条</span>
          </div>
          <ElButton type="primary" @click="openCreate">新增轮播图</ElButton>
        </div>
      </template>

      <div class="banner-toolbar">
        <ElInput
          v-model="keyword"
          placeholder="搜索跳转路径"
          clearable
          class="toolbar-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <ElSelect
          v-model="statusFilter"
          clearable
          placeholder="全部状态"
          class="toolbar-status"
          @change="handleSearch"
        >
          <ElOption label="启用" :value="1" />
          <ElOption label="禁用" :value="0" />
        </ElSelect>
        <ElButton type="primary" @click="handleSearch">查询</ElButton>
        <ElButton @click="handleReset">重置</ElButton>
      </div>

      <ElTable v-loading="loading" :data="rows" border stripe row-key="id">
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn label="图片" width="140">
          <template #default="{ row }">
            <img
              v-if="row.image"
              :src="resolveAssetUrl(row.image)"
              alt=""
              class="table-image"
            />
            <span v-else>-</span>
          </template>
        </ElTableColumn>
        <ElTableColumn label="跳转类型" width="110">
          <template #default="{ row }">
            <ElTag :type="linkModeTagType(row.link)" size="small">
              {{ linkModeLabel(row.link) }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="link" label="跳转路径" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ row.link || '-' }}</template>
        </ElTableColumn>
        <ElTableColumn label="状态" width="90">
          <template #default="{ row }">
            <ElTag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="createTime" label="创建时间" width="170" />
        <ElTableColumn prop="updateTime" label="更新时间" width="170" />
        <ElTableColumn label="操作" width="150" :fixed="appStore.mobile ? false : 'right'">
          <template #default="{ row }">
            <ElButton link type="primary" @click="openEdit(row)">编辑</ElButton>
            <ElButton link type="danger" @click="handleDelete(row)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="banner-pagination">
        <ElPagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="load"
          @size-change="handleSizeChange"
        />
      </div>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增轮播图' : '编辑轮播图'"
      width="680px"
      destroy-on-close
    >
      <ElForm ref="formRef" :model="form" :rules="rules" label-width="100px">
        <ElFormItem label="轮播图片" prop="image">
          <div class="image-field">
            <label class="image-uploader">
              <img
                v-if="form.image"
                :src="resolveAssetUrl(form.image)"
                alt=""
                class="image-preview"
              />
              <span v-else class="image-placeholder">点击上传图片</span>
              <span v-if="uploadingImage" class="image-mask">上传中...</span>
              <input
                type="file"
                class="image-input"
                accept="image/jpeg,image/png,image/gif,image/webp"
                @change="handleImageChange"
              />
            </label>
            <div class="image-tips">
              <span class="image-tip-highlight">建议尺寸：375 × 180</span>
              <span>支持 jpg、png、gif、webp，最大 5MB</span>
              <ElButton v-if="form.image" link type="danger" @click="form.image = ''">
                移除图片
              </ElButton>
            </div>
          </div>
        </ElFormItem>

        <ElFormItem label="跳转类型">
          <div class="mode-field">
            <ElRadioGroup v-model="form.mode">
              <ElRadio value="song">歌曲</ElRadio>
              <ElRadio value="songList">歌单</ElRadio>
              <ElRadio value="custom">自定义</ElRadio>
            </ElRadioGroup>
            <div class="field-tip">跳转地址可不填，留空时点击轮播图不跳转</div>
          </div>
        </ElFormItem>

        <template v-if="form.mode === 'song'">
          <ElFormItem label="跳转歌曲">
            <div class="picker-field">
              <ElInput
                :model-value="form.songName"
                readonly
                placeholder="请选择歌曲"
                class="picker-input"
              >
                <template #append>
                  <ElButton @click="songPickerVisible = true">选择歌曲</ElButton>
                </template>
              </ElInput>
              <ElButton v-if="form.songId" link type="danger" @click="clearSong">清除</ElButton>
            </div>
          </ElFormItem>
        </template>

        <template v-else-if="form.mode === 'songList'">
          <ElFormItem label="跳转歌单">
            <div class="picker-field">
              <ElInput
                :model-value="form.songListName"
                readonly
                placeholder="请选择歌单"
                class="picker-input"
              >
                <template #append>
                  <ElButton @click="songListPickerVisible = true">选择歌单</ElButton>
                </template>
              </ElInput>
              <ElButton v-if="form.songListId" link type="danger" @click="clearSongList">
                清除
              </ElButton>
            </div>
          </ElFormItem>
          <ElFormItem label="标题名称">
            <ElInput
              v-model="form.title"
              maxlength="100"
              show-word-limit
              placeholder="请输入标题名称"
            />
          </ElFormItem>
        </template>

        <template v-else>
          <ElFormItem label="跳转链接">
            <div class="custom-link-field">
              <ElInput
                v-model="form.customLink"
                clearable
                placeholder="https://example.com 或 /pages/..."
              />
              <div class="field-tip">
                支持 http(s) 开头的外部链接，或以 /pages/ 开头的站内路径
              </div>
            </div>
          </ElFormItem>
        </template>

        <ElFormItem label="启用状态">
          <ElSwitch v-model="form.status" :active-value="1" :inactive-value="0" />
        </ElFormItem>
      </ElForm>

      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="saving" @click="submit">保存</ElButton>
      </template>
    </ElDialog>

    <SongSelectDialog
      v-model="songPickerVisible"
      :selected-id="form.songId || 0"
      @confirm="handleSongSelected"
    />
    <SongListSelectDialog
      v-model="songListPickerVisible"
      :selected-id="form.songListId || 0"
      @confirm="handleSongListSelected"
    />
  </div>
</template>

<style scoped>
  .banner-page {
    padding: 16px;
  }

  .banner-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .banner-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .banner-total {
    margin-left: 12px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .banner-toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    margin-bottom: 16px;
  }

  .toolbar-input {
    width: 240px;
  }

  .toolbar-status {
    width: 140px;
  }

  .banner-pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }

  .table-image {
    display: block;
    width: 88px;
    height: 48px;
    object-fit: cover;
    border-radius: 4px;
  }

  .image-field {
    display: flex;
    flex-direction: column;
    gap: 8px;
    width: 100%;
  }

  .image-uploader {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 180px;
    height: 100px;
    overflow: hidden;
    cursor: pointer;
    background: var(--el-fill-color-lighter);
    border: 1px dashed var(--el-border-color-darker);
    border-radius: 6px;
    transition: border-color 0.2s;
  }

  .image-uploader:hover {
    border-color: var(--el-color-primary);
  }

  .image-preview {
    width: 100%;
    height: 100%;
    object-fit: contain;
    background: #fff;
  }

  .image-placeholder {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .image-mask {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #fff;
    background: rgb(0 0 0 / 45%);
  }

  .image-input {
    display: none;
  }

  .image-tips {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .image-tip-highlight {
    font-weight: 600;
    color: var(--el-color-primary);
  }

  .picker-field {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
  }

  .picker-input {
    flex: 1;
  }

  .mode-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .custom-link-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
    width: 100%;
  }

  .field-tip {
    font-size: 12px;
    line-height: 18px;
    color: var(--el-text-color-secondary);
  }
</style>
