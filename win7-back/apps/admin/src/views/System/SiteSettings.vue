<script setup lang="ts">
  import { onMounted, reactive, ref } from 'vue'
  import {
    ElButton,
    ElCard,
    ElDivider,
    ElForm,
    ElFormItem,
    ElInput,
    ElMessage,
    type FormInstance
  } from 'element-plus'
  import {
    getSiteSettings,
    updateSiteSettings,
    uploadSiteLogo,
    uploadDefaultImage,
    type DefaultImageType,
    type SiteSettings
  } from '@/api/system'
  import { resolveAssetUrl } from '@/request/backend'

  type DefaultImageField = 'defaultSongCover' | 'defaultSongListCover' | 'defaultUserAvatar'

  interface DefaultImageItem {
    field: DefaultImageField
    label: string
    type: DefaultImageType
    tip: string
  }

  const defaultImages: DefaultImageItem[] = [
    {
      field: 'defaultSongCover',
      label: '歌曲缺省图',
      type: 'song-cover',
      tip: '歌曲没有封面时展示，建议使用正方形图片'
    },
    {
      field: 'defaultSongListCover',
      label: '歌单缺省图',
      type: 'song-list-cover',
      tip: '歌单没有封面时展示，建议使用正方形图片'
    },
    {
      field: 'defaultUserAvatar',
      label: '用户缺省头像',
      type: 'user-avatar',
      tip: '用户没有头像时展示，建议使用正方形图片'
    }
  ]

  const formRef = ref<FormInstance>()
  const loading = ref(false)
  const saving = ref(false)
  const uploadingField = ref('')
  const form = reactive<SiteSettings>({
    siteName: '',
    siteLogo: '',
    defaultSongCover: '',
    defaultSongListCover: '',
    defaultUserAvatar: '',
    icpNumber: '',
    icpLink: ''
  })

  const validateIcpLink = (
    _rule: unknown,
    value: string,
    callback: (error?: Error) => void
  ) => {
    if (!value || /^https?:\/\/.+/.test(value)) {
      callback()
      return
    }
    callback(new Error('请输入 http:// 或 https:// 开头的链接'))
  }

  const rules = {
    siteName: [
      { required: true, message: '请输入网站名称', trigger: 'blur' },
      { max: 100, message: '网站名称不能超过100个字符', trigger: 'blur' }
    ],
    icpNumber: [{ max: 100, message: '备案号不能超过100个字符', trigger: 'blur' }],
    icpLink: [{ validator: validateIcpLink, trigger: 'blur' }]
  }

  const loadSettings = async () => {
    loading.value = true
    try {
      const res = await getSiteSettings()
      form.siteName = res.data.siteName || ''
      form.siteLogo = res.data.siteLogo || ''
      form.defaultSongCover = res.data.defaultSongCover || ''
      form.defaultSongListCover = res.data.defaultSongListCover || ''
      form.defaultUserAvatar = res.data.defaultUserAvatar || ''
      form.icpNumber = res.data.icpNumber || ''
      form.icpLink = res.data.icpLink || ''
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      loading.value = false
    }
  }

  const validateImage = (file: File) => {
    if (!file.type.startsWith('image/')) {
      ElMessage.error('只能上传图片文件')
      return false
    }
    if (file.size > 5 * 1024 * 1024) {
      ElMessage.error('图片大小不能超过 5MB')
      return false
    }
    return true
  }

  const handleLogoChange = async (event: Event) => {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    if (!file || uploadingField.value) return
    if (!validateImage(file)) {
      input.value = ''
      return
    }
    uploadingField.value = 'siteLogo'
    try {
      const res = await uploadSiteLogo(file)
      form.siteLogo = res.data
      ElMessage.success('图标上传成功，保存配置后生效')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      uploadingField.value = ''
      input.value = ''
    }
  }

  const handleDefaultImageChange = async (event: Event, image: DefaultImageItem) => {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    if (!file || uploadingField.value) return
    if (!validateImage(file)) {
      input.value = ''
      return
    }
    uploadingField.value = image.field
    try {
      const res = await uploadDefaultImage(image.type, file)
      form[image.field] = res.data
      ElMessage.success('图片上传成功，保存配置后生效')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      uploadingField.value = ''
      input.value = ''
    }
  }

  const handleSave = async () => {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return
    saving.value = true
    try {
      const res = await updateSiteSettings({
        siteName: form.siteName.trim(),
        siteLogo: form.siteLogo || '',
        defaultSongCover: form.defaultSongCover || '',
        defaultSongListCover: form.defaultSongListCover || '',
        defaultUserAvatar: form.defaultUserAvatar || '',
        icpNumber: form.icpNumber.trim(),
        icpLink: form.icpLink.trim()
      })
      form.siteName = res.data.siteName
      form.siteLogo = res.data.siteLogo || ''
      form.defaultSongCover = res.data.defaultSongCover || ''
      form.defaultSongListCover = res.data.defaultSongListCover || ''
      form.defaultUserAvatar = res.data.defaultUserAvatar || ''
      form.icpNumber = res.data.icpNumber || ''
      form.icpLink = res.data.icpLink || ''
      ElMessage.success('配置保存成功')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      saving.value = false
    }
  }

  onMounted(loadSettings)
</script>

<template>
  <div class="settings-page">
    <ElCard v-loading="loading" shadow="never">
      <template #header>
        <span class="settings-title">系统配置</span>
      </template>

      <ElForm
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        class="settings-form"
      >
        <ElFormItem label="网站名称" prop="siteName">
          <ElInput
            v-model="form.siteName"
            maxlength="100"
            show-word-limit
            placeholder="请输入网站名称"
          />
        </ElFormItem>

        <ElFormItem label="站点图标" prop="siteLogo">
          <div class="logo-field">
            <label class="logo-uploader">
              <img
                v-if="form.siteLogo"
                :src="resolveAssetUrl(form.siteLogo)"
                alt="站点图标"
                class="logo-image"
              />
              <span v-else class="logo-placeholder">
                <span class="logo-plus">+</span>
                <span>点击上传图标</span>
              </span>
              <span v-if="uploadingField === 'siteLogo'" class="logo-mask">上传中...</span>
              <input
                type="file"
                class="logo-input"
                accept="image/jpeg,image/png,image/gif,image/webp"
                @change="handleLogoChange"
              />
            </label>
            <div class="logo-tips">
              <span>支持 jpg、png、gif、webp，最大 5MB</span>
              <ElButton v-if="form.siteLogo" link type="danger" @click="form.siteLogo = ''">
                移除图标
              </ElButton>
            </div>
          </div>
        </ElFormItem>

        <ElDivider content-position="left">缺省图设置</ElDivider>

        <ElFormItem
          v-for="image in defaultImages"
          :key="image.field"
          :label="image.label"
          :prop="image.field"
        >
          <div class="logo-field">
            <label class="logo-uploader">
              <img
                v-if="form[image.field]"
                :src="resolveAssetUrl(form[image.field])"
                :alt="image.label"
                class="logo-image"
              />
              <span v-else class="logo-placeholder">
                <span class="logo-plus">+</span>
                <span>点击上传图片</span>
              </span>
              <span v-if="uploadingField === image.field" class="logo-mask">上传中...</span>
              <input
                type="file"
                class="logo-input"
                accept="image/jpeg,image/png,image/gif,image/webp"
                @change="handleDefaultImageChange($event, image)"
              />
            </label>
            <div class="logo-tips">
              <span class="default-tip">{{ image.tip }}</span>
              <span>支持 jpg、png、gif、webp，最大 5MB</span>
              <ElButton
                v-if="form[image.field]"
                link
                type="danger"
                @click="form[image.field] = ''"
              >
                移除图片
              </ElButton>
            </div>
          </div>
        </ElFormItem>

        <ElDivider content-position="left">备案信息</ElDivider>

        <ElFormItem label="ICP 备案号" prop="icpNumber">
          <ElInput
            v-model="form.icpNumber"
            maxlength="100"
            show-word-limit
            placeholder="如：粤ICP备2026000000号-1"
          />
        </ElFormItem>

        <ElFormItem label="备案链接" prop="icpLink">
          <ElInput
            v-model="form.icpLink"
            maxlength="255"
            placeholder="https://beian.miit.gov.cn/"
          />
        </ElFormItem>

        <ElFormItem>
          <ElButton type="primary" :loading="saving" @click="handleSave">保存配置</ElButton>
          <ElButton @click="loadSettings">重置</ElButton>
        </ElFormItem>
      </ElForm>
    </ElCard>
  </div>
</template>

<style scoped>
  .settings-page {
    padding: 16px;
  }

  .settings-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .settings-form {
    max-width: 640px;
    padding-top: 8px;
  }

  .logo-field {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .logo-uploader {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 120px;
    height: 120px;
    overflow: hidden;
    cursor: pointer;
    background: var(--el-fill-color-lighter);
    border: 1px dashed var(--el-border-color-darker);
    border-radius: 8px;
    transition: border-color 0.2s;
  }

  .logo-uploader:hover {
    border-color: var(--el-color-primary);
  }

  .logo-image {
    width: 100%;
    height: 100%;
    object-fit: contain;
    background: #fff;
  }

  .logo-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .logo-plus {
    font-size: 28px;
    line-height: 1;
  }

  .logo-mask {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #fff;
    background: rgb(0 0 0 / 45%);
  }

  .logo-input {
    display: none;
  }

  .logo-tips {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .default-tip {
    font-weight: 600;
    color: var(--el-color-primary);
  }
</style>
