<script setup lang="ts">
  import { onMounted, reactive, ref } from 'vue'
  import {
    ElButton,
    ElCard,
    ElDialog,
    ElForm,
    ElFormItem,
    ElInput,
    ElMessage,
    ElOption,
    ElPagination,
    ElSelect,
    ElSwitch,
    ElTable,
    ElTableColumn,
    ElTag,
    type FormInstance
  } from 'element-plus'
  import { useAppStore } from '@/store/modules/app'
  import { resolveAssetUrl } from '@/request/backend'
  import {
    getAppUserPage,
    resetAppUserPassword,
    updateAppUser,
    type AppUserItem
  } from '@/api/user'

  const appStore = useAppStore()

  const loading = ref(false)
  const rows = ref<AppUserItem[]>([])
  const total = ref(0)
  const keyword = ref('')
  const statusFilter = ref<number | string>('')
  const page = reactive({
    current: 1,
    size: 10
  })

  const editVisible = ref(false)
  const editSaving = ref(false)
  const editFormRef = ref<FormInstance>()
  const editForm = reactive({
    id: 0,
    username: '',
    nickname: '',
    sex: 0,
    signature: '',
    status: 1
  })

  const passwordVisible = ref(false)
  const passwordSaving = ref(false)
  const passwordFormRef = ref<FormInstance>()
  const passwordUserId = ref(0)
  const passwordForm = reactive({
    username: '',
    newPassword: '',
    confirmPassword: ''
  })

  const editRules = {
    nickname: [
      { required: true, message: '请输入昵称', trigger: 'blur' },
      { max: 50, message: '昵称不能超过50个字符', trigger: 'blur' }
    ]
  }

  const passwordRules = {
    newPassword: [
      { required: true, message: '请输入新密码', trigger: 'blur' },
      { min: 6, max: 64, message: '密码长度需在 6 到 64 个字符之间', trigger: 'blur' }
    ],
    confirmPassword: [{ required: true, message: '请再次输入新密码', trigger: 'blur' }]
  }

  const sexText = (sex?: number) => {
    if (sex === 1) return '男'
    if (sex === 2) return '女'
    return '保密'
  }

  const load = async () => {
    loading.value = true
    try {
      const res = await getAppUserPage({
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

  const openEdit = (row: Partial<AppUserItem>) => {
    editForm.id = row.id ?? 0
    editForm.username = row.username || ''
    editForm.nickname = row.nickname || ''
    editForm.sex = row.sex ?? 0
    editForm.signature = row.signature || ''
    editForm.status = row.status === 0 ? 0 : 1
    editVisible.value = true
  }

  const submitEdit = async () => {
    const valid = await editFormRef.value?.validate().catch(() => false)
    if (!valid) return

    editSaving.value = true
    try {
      await updateAppUser(editForm.id, {
        nickname: editForm.nickname.trim(),
        sex: editForm.sex,
        signature: editForm.signature.trim(),
        status: editForm.status
      })
      ElMessage.success('保存成功')
      editVisible.value = false
      await load()
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      editSaving.value = false
    }
  }

  const openResetPassword = (row: Partial<AppUserItem>) => {
    if (row.id == null) return
    passwordUserId.value = row.id
    passwordForm.username = row.username || ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordVisible.value = true
  }

  const submitResetPassword = async () => {
    const valid = await passwordFormRef.value?.validate().catch(() => false)
    if (!valid) return
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      ElMessage.warning('两次输入的新密码不一致')
      return
    }

    passwordSaving.value = true
    try {
      await resetAppUserPassword(passwordUserId.value, passwordForm.newPassword)
      ElMessage.success('密码重置成功')
      passwordVisible.value = false
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      passwordSaving.value = false
    }
  }

  onMounted(load)
</script>

<template>
  <div class="user-page">
    <ElCard shadow="never">
      <template #header>
        <div class="user-header">
          <div>
            <span class="user-title">用户管理</span>
            <span class="user-total">共 {{ total }} 人</span>
          </div>
        </div>
      </template>

      <div class="user-toolbar">
        <ElInput
          v-model="keyword"
          placeholder="搜索用户名或昵称"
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
          <ElOption label="正常" :value="1" />
          <ElOption label="禁用" :value="0" />
        </ElSelect>
        <ElButton type="primary" @click="handleSearch">查询</ElButton>
        <ElButton @click="handleReset">重置</ElButton>
      </div>

      <ElTable v-loading="loading" :data="rows" border stripe row-key="id">
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn label="头像" width="80">
          <template #default="{ row }">
            <img
              v-if="row.avatar"
              :src="resolveAssetUrl(row.avatar)"
              alt=""
              class="user-avatar"
            />
            <div v-else class="user-avatar user-avatar--empty">
              {{ (row.nickname || row.username || '?').slice(0, 1) }}
            </div>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="username" label="用户名" min-width="130" show-overflow-tooltip />
        <ElTableColumn prop="nickname" label="昵称" min-width="130" show-overflow-tooltip />
        <ElTableColumn label="性别" width="80">
          <template #default="{ row }">{{ sexText(row.sex) }}</template>
        </ElTableColumn>
        <ElTableColumn label="个性签名" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.signature || '-' }}</template>
        </ElTableColumn>
        <ElTableColumn label="状态" width="90">
          <template #default="{ row }">
            <ElTag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="createTime" label="注册时间" width="170" />
        <ElTableColumn
          label="操作"
          width="170"
          :fixed="appStore.mobile ? false : 'right'"
        >
          <template #default="{ row }">
            <ElButton link type="primary" @click="openEdit(row)">编辑</ElButton>
            <ElButton link type="warning" @click="openResetPassword(row)">重置密码</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="user-pagination">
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

    <ElDialog v-model="editVisible" title="编辑用户" width="520px" destroy-on-close>
      <ElForm ref="editFormRef" :model="editForm" :rules="editRules" label-width="90px">
        <ElFormItem label="用户名">
          <ElInput :model-value="editForm.username" readonly />
        </ElFormItem>
        <ElFormItem label="昵称" prop="nickname">
          <ElInput v-model="editForm.nickname" maxlength="50" show-word-limit placeholder="请输入昵称" />
        </ElFormItem>
        <ElFormItem label="性别">
          <ElSelect v-model="editForm.sex" class="field-full">
            <ElOption label="保密" :value="0" />
            <ElOption label="男" :value="1" />
            <ElOption label="女" :value="2" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="个性签名">
          <ElInput
            v-model="editForm.signature"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请输入个性签名"
          />
        </ElFormItem>
        <ElFormItem label="账号状态">
          <ElSwitch v-model="editForm.status" :active-value="1" :inactive-value="0" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="editVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="editSaving" @click="submitEdit">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="passwordVisible" title="重置密码" width="440px" destroy-on-close>
      <ElForm ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="90px">
        <ElFormItem label="用户名">
          <ElInput :model-value="passwordForm.username" readonly />
        </ElFormItem>
        <ElFormItem label="新密码" prop="newPassword">
          <ElInput
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            placeholder="6-64 位字符"
            autocomplete="new-password"
          />
        </ElFormItem>
        <ElFormItem label="确认密码" prop="confirmPassword">
          <ElInput
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
            autocomplete="new-password"
          />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="passwordVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="passwordSaving" @click="submitResetPassword">
          确定
        </ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<style scoped>
  .user-page {
    padding: 16px;
  }

  .user-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .user-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .user-total {
    margin-left: 12px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .user-toolbar {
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

  .user-pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }

  .user-avatar {
    display: block;
    width: 36px;
    height: 36px;
    object-fit: cover;
    border-radius: 50%;
  }

  .user-avatar--empty {
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    color: #fff;
    background: linear-gradient(135deg, #31c27c, #1677ff);
  }

  .field-full {
    width: 100%;
  }
</style>
