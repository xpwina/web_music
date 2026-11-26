<script setup lang="ts">
  import { computed, onMounted, reactive, ref, type PropType } from 'vue'
  import {
    ElButton,
    ElCard,
    ElDialog,
    ElForm,
    ElFormItem,
    ElInput,
    ElInputNumber,
    ElMessage,
    ElMessageBox,
    ElOption,
    ElPagination,
    ElSelect,
    ElSwitch,
    ElTable,
    ElTableColumn,
    type FormInstance,
    type TableInstance
  } from 'element-plus'
  import type { CrudApi, CrudColumn, CrudField, CrudOption } from '../crud-types'
  import { useAppStore } from '@/store/modules/app'
  import { resolveAssetUrl } from '@/request/backend'

  const props = defineProps({
    title: {
      type: String,
      required: true
    },
    api: {
      type: Object as PropType<CrudApi<any>>,
      required: true
    },
    columns: {
      type: Array as PropType<CrudColumn[]>,
      default: () => []
    },
    fields: {
      type: Array as PropType<CrudField[]>,
      default: () => []
    },
    defaultForm: {
      type: Object as PropType<Record<string, any>>,
      default: () => ({})
    },
    searchPlaceholder: {
      type: String,
      default: '输入关键词搜索'
    },
    statusOptions: {
      type: Array as PropType<CrudOption[]>,
      default: () => [
        { label: '正常', value: 1 },
        { label: '禁用 / 下架', value: 0 }
      ]
    },
    actionWidth: {
      type: [Number, String],
      default: 150
    },
    selectable: {
      type: Boolean,
      default: false
    }
  })

  const appStore = useAppStore()
  const loading = ref(false)
  const submitting = ref(false)
  const rows = ref<any[]>([])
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
  const form = reactive<Record<string, any>>({})
  const uploadingField = ref<string | null>(null)
  const tableRef = ref<TableInstance>()
  const selectedRows = ref<any[]>([])

  const dialogTitle = computed(() => {
    return `${editingId.value == null ? '新增' : '编辑'}${props.title}`
  })

  const resetForm = (data: Record<string, any>) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, JSON.parse(JSON.stringify(data || {})))
  }

  const load = async () => {
    loading.value = true
    try {
      const res = await props.api.page({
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

  const openCreate = () => {
    editingId.value = null
    resetForm(props.defaultForm)
    dialogVisible.value = true
  }

  const openEdit = (row: any) => {
    editingId.value = row.id
    const data: Record<string, any> = {}
    props.fields.forEach((field) => {
      data[field.prop] = row[field.prop]
    })
    resetForm(data)
    dialogVisible.value = true
  }

  const buildPayload = () => {
    const payload: Record<string, any> = {}
    props.fields.forEach((field) => {
      let value = form[field.prop]
      if (!field.required && value === '') {
        value = null
      }
      if ((field.type === 'select' || field.type === 'number') && (value === '' || value === undefined)) {
        value = null
      }
      payload[field.prop] = value
    })
    return payload
  }

  const submit = async () => {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return

    submitting.value = true
    try {
      const payload = buildPayload()
      if (editingId.value == null) {
        if (!props.api.create) return
        await props.api.create(payload)
      } else {
        await props.api.update(editingId.value, payload)
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await load()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      submitting.value = false
    }
  }

  const handleDelete = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确定删除这条${props.title}吗？`, '提示', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }

    try {
      await props.api.remove(row.id)
      ElMessage.success('删除成功')
      if (rows.value.length === 1 && page.current > 1) {
        page.current -= 1
      }
      await load()
    } catch {
      // 请求错误已由 request 层提示
    }
  }

  const handleImageChange = async (event: Event, field: CrudField) => {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    if (!file || uploadingField.value) return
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
    const upload = props.api.upload
    if (!upload) {
      ElMessage.error('当前模块未配置上传接口')
      input.value = ''
      return
    }
    uploadingField.value = field.prop
    try {
      const res = await upload(file)
      form[field.prop] = res.data
      ElMessage.success('图片上传成功')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      uploadingField.value = null
      input.value = ''
    }
  }

  const handleSelectionChange = (rows: any[]) => {
    selectedRows.value = rows
  }

  const clearSelection = () => {
    tableRef.value?.clearSelection()
    selectedRows.value = []
  }

  const formatCell = (column: CrudColumn, row: any) => {
    if (column.formatter) return column.formatter(row)
    const value = row[column.prop]
    return value === null || value === undefined || value === '' ? '-' : String(value)
  }

  onMounted(load)

  defineExpose({
    reload: load
  })
</script>

<template>
  <div class="crud-page">
    <ElCard shadow="never">
      <template #header>
        <div class="crud-header">
          <div>
            <span class="crud-title">{{ title }}管理</span>
            <span class="crud-total">共 {{ total }} 条</span>
          </div>
          <div class="crud-header-actions">
            <slot name="header-actions">
              <ElButton v-if="api.create" type="primary" @click="openCreate">
                新增{{ title }}
              </ElButton>
            </slot>
          </div>
        </div>
      </template>

      <div class="crud-toolbar">
        <ElInput
          v-model="keyword"
          :placeholder="searchPlaceholder"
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
          <ElOption
            v-for="option in statusOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </ElSelect>
        <ElButton type="primary" @click="handleSearch">查询</ElButton>
        <ElButton @click="handleReset">重置</ElButton>
      </div>

      <div v-if="selectable && selectedRows.length" class="crud-bulk">
        <span class="crud-bulk-tip">已选 {{ selectedRows.length }} 项</span>
        <slot name="bulk-actions" :rows="selectedRows" :clear="clearSelection" />
      </div>

      <ElTable
        ref="tableRef"
        v-loading="loading"
        :data="rows"
        border
        stripe
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <ElTableColumn v-if="selectable" type="selection" width="48" />
        <ElTableColumn
          v-for="column in columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :width="column.width"
        >
          <template #default="{ row }">
            <img
              v-if="column.type === 'image' && row[column.prop]"
              :src="resolveAssetUrl(row[column.prop])"
              alt=""
              class="table-image"
            />
            <span v-else>{{ formatCell(column, row) }}</span>
          </template>
        </ElTableColumn>
        <ElTableColumn
          label="操作"
          :width="actionWidth"
          :fixed="appStore.mobile ? false : 'right'"
        >
          <template #default="{ row }">
            <ElButton link type="primary" @click="openEdit(row)">编辑</ElButton>
            <ElButton link type="danger" @click="handleDelete(row)">删除</ElButton>
            <slot name="actions" :row="row" />
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="crud-pagination">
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

    <ElDialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <ElForm ref="formRef" :model="form" label-width="100px">
        <ElFormItem
          v-for="field in fields"
          :key="field.prop"
          :label="field.label"
          :prop="field.prop"
          :rules="
            field.required
              ? [
                  {
                    required: true,
                    message: `${field.type === 'image' ? '请上传' : '请输入'}${field.label}`,
                    trigger: field.type === 'image' ? 'change' : 'blur'
                  }
                ]
              : []
          "
        >
          <ElInput
            v-if="!field.type || field.type === 'input'"
            v-model="form[field.prop]"
            :placeholder="field.placeholder || `请输入${field.label}`"
            clearable
          />
          <ElInput
            v-else-if="field.type === 'textarea'"
            v-model="form[field.prop]"
            type="textarea"
            :rows="3"
            :placeholder="field.placeholder || `请输入${field.label}`"
          />
          <ElInputNumber
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :min="field.min ?? 0"
            :max="field.max"
            controls-position="right"
            class="field-full"
          />
          <ElSwitch
            v-else-if="field.type === 'switch'"
            v-model="form[field.prop]"
            :active-value="1"
            :inactive-value="0"
          />
          <ElSelect
            v-else-if="field.type === 'select'"
            v-model="form[field.prop]"
            clearable
            :filterable="field.filterable"
            :placeholder="field.placeholder || `请选择${field.label}`"
            class="field-full"
          >
            <ElOption
              v-for="option in field.options || []"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </ElSelect>
          <div v-else-if="field.type === 'image'" class="image-field">
            <label class="image-uploader">
              <img
                v-if="form[field.prop]"
                :src="resolveAssetUrl(form[field.prop])"
                alt=""
                class="image-preview"
              />
              <span v-else class="image-placeholder">点击上传图片</span>
              <span v-if="uploadingField === field.prop" class="image-mask">上传中...</span>
              <input
                type="file"
                class="image-input"
                accept="image/jpeg,image/png,image/gif,image/webp"
                @change="handleImageChange($event, field)"
              />
            </label>
            <div class="image-tips">
              <span v-if="field.tip" class="image-tip-highlight">{{ field.tip }}</span>
              <span>支持 jpg、png、gif、webp，最大 5MB</span>
              <ElButton
                v-if="form[field.prop]"
                link
                type="danger"
                @click="form[field.prop] = ''"
              >
                移除图片
              </ElButton>
            </div>
          </div>
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="submitting" @click="submit">保存</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<style scoped>
  .crud-page {
    padding: 16px;
  }

  .crud-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 8px 12px;
  }

  .crud-header-actions {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .crud-header-actions :deep(.el-button + .el-button) {
    margin-left: 0;
  }

  .crud-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .crud-total {
    margin-left: 12px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .crud-toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    margin-bottom: 16px;
  }

  .crud-bulk {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
  }

  .crud-bulk-tip {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .toolbar-input {
    width: 240px;
  }

  .toolbar-status {
    width: 140px;
  }

  .field-full {
    width: 100%;
  }

  .crud-pagination {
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

  @media (max-width: 768px) {
    .crud-page {
      padding: 10px;
    }

    .crud-header {
      flex-direction: column;
      align-items: stretch;
    }

    .crud-header-actions {
      width: 100%;
    }
  }
</style>
