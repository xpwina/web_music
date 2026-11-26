<script setup lang="ts">
  import { reactive, ref } from 'vue'
  import {
    ElButton,
    ElDialog,
    ElDropdown,
    ElDropdownItem,
    ElDropdownMenu,
    ElForm,
    ElFormItem,
    ElInput,
    ElMessage,
    ElMessageBox,
    type FormInstance
  } from 'element-plus'
  import { useI18n } from 'vue-i18n'
  import { useUserStore } from '@/store/modules/user'
  import { changeAdminPasswordApi, logoutApi } from '@/api/login'

  const userStore = useUserStore()

  const prefixCls = 'v-user-info'

  const { t } = useI18n()

  const passwordVisible = ref(false)
  const passwordSaving = ref(false)
  const passwordFormRef = ref<FormInstance>()

  const passwordForm = reactive({
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  })

  const passwordRules = {
    oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
    newPassword: [
      { required: true, message: '请输入新密码', trigger: 'blur' },
      { min: 6, max: 64, message: '新密码长度需在 6 到 64 个字符之间', trigger: 'blur' }
    ],
    confirmPassword: [{ required: true, message: '请再次输入新密码', trigger: 'blur' }]
  }

  const loginOut = async () => {
    try {
      await ElMessageBox.confirm(t('common.loginOutMessage'), t('common.reminder'), {
        confirmButtonText: t('common.ok'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      })
    } catch {
      return
    }

    try {
      await logoutApi()
    } finally {
      await userStore.logout()
    }
  }

  const toDocument = () => {
    window.open('https://docs.element-plus-admin.cn/')
  }

  const openPasswordDialog = () => {
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordVisible.value = true
  }

  const submitPassword = async () => {
    const valid = await passwordFormRef.value?.validate().catch(() => false)
    if (!valid) return
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      ElMessage.warning('两次输入的新密码不一致')
      return
    }

    passwordSaving.value = true
    try {
      await changeAdminPasswordApi({
        oldPassword: passwordForm.oldPassword,
        newPassword: passwordForm.newPassword
      })
      ElMessage.success('密码修改成功')
      passwordVisible.value = false
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      passwordSaving.value = false
    }
  }
</script>

<template>
  <ElDropdown class="header-action" :class="prefixCls" trigger="click">
    <div class="flex items-center">
      <img
        src="@/assets/imgs/avatar.jpg"
        alt=""
        class="w-[calc(var(--logo-height)-25px)] rounded-[50%]"
      />
      <span class="<lg:hidden text-14px pl-[5px] text-[var(--top-header-text-color)]">{{
        userStore.userInfo?.username
      }}</span>
    </div>
    <template #dropdown>
      <ElDropdownMenu>
        <ElDropdownItem>
          <div @click="toDocument">{{ t('common.document') }}</div>
        </ElDropdownItem>
        <ElDropdownItem>
          <div @click="openPasswordDialog">修改密码</div>
        </ElDropdownItem>
        <ElDropdownItem divided>
          <div @click="loginOut">{{ t('common.loginOut') }}</div>
        </ElDropdownItem>
      </ElDropdownMenu>
    </template>
  </ElDropdown>

  <ElDialog
    v-model="passwordVisible"
    title="修改密码"
    width="440px"
    append-to-body
    destroy-on-close
  >
    <ElForm
      ref="passwordFormRef"
      :model="passwordForm"
      :rules="passwordRules"
      label-width="90px"
    >
      <ElFormItem label="原密码" prop="oldPassword">
        <ElInput
          v-model="passwordForm.oldPassword"
          type="password"
          show-password
          placeholder="请输入原密码"
          autocomplete="current-password"
        />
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
      <ElButton type="primary" :loading="passwordSaving" @click="submitPassword">确定</ElButton>
    </template>
  </ElDialog>
</template>
