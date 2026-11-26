<script setup lang="ts">
  import { onMounted, reactive, ref } from 'vue'
  import {
    ElButton,
    ElCard,
    ElForm,
    ElFormItem,
    ElInput,
    ElMessage,
    ElTag
  } from 'element-plus'
  import {
    getAboutContent,
    getSiteSettings,
    updateAboutContent,
    type AboutContent
  } from '@/api/system'
  import { resolveAssetUrl } from '@/request/backend'

  const loading = ref(false)
  const saving = ref(false)
  const siteName = ref('音乐播放器')
  const siteLogo = ref('')

  const form = reactive<AboutContent>({
    version: '',
    intro: '',
    features: '',
    contact: '',
    copyright: ''
  })

  const load = async () => {
    loading.value = true
    try {
      const [settingsRes, aboutRes] = await Promise.all([getSiteSettings(), getAboutContent()])
      siteName.value = settingsRes.data.siteName || siteName.value
      siteLogo.value = settingsRes.data.siteLogo || ''
      Object.assign(form, aboutRes.data)
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      loading.value = false
    }
  }

  const handleSave = async () => {
    saving.value = true
    try {
      const res = await updateAboutContent({
        version: form.version.trim(),
        intro: form.intro.trim(),
        features: form.features.trim(),
        contact: form.contact.trim(),
        copyright: form.copyright.trim()
      })
      Object.assign(form, res.data)
      ElMessage.success('关于页面保存成功')
    } catch {
      // 请求错误已由 request 层提示
    } finally {
      saving.value = false
    }
  }

  onMounted(load)
</script>

<template>
  <div class="about-page">
    <ElCard v-loading="loading" shadow="never">
      <template #header>
        <div class="about-header">
          <span class="about-title">关于页面配置</span>
          <span class="about-tip">以下内容将展示在前台「关于」页面</span>
        </div>
      </template>

      <div class="about-brand">
        <img
          v-if="siteLogo"
          :src="resolveAssetUrl(siteLogo)"
          class="brand-logo"
          alt="站点图标"
        />
        <div v-else class="brand-logo brand-logo--empty">♪</div>
        <div class="brand-info">
          <div class="brand-name">{{ siteName }}</div>
          <div class="brand-desc">前台关于页会同时展示站点图标与名称</div>
        </div>
        <ElTag v-if="form.version" type="success" effect="light">v{{ form.version }}</ElTag>
      </div>

      <ElForm :model="form" label-width="100px" class="about-form">
        <ElFormItem label="版本号" prop="version">
          <ElInput
            v-model="form.version"
            maxlength="50"
            show-word-limit
            placeholder="例如 1.0.0"
          />
        </ElFormItem>

        <ElFormItem label="应用介绍" prop="intro">
          <ElInput
            v-model="form.intro"
            type="textarea"
            :rows="4"
            maxlength="1000"
            show-word-limit
            placeholder="请输入应用介绍"
          />
        </ElFormItem>

        <ElFormItem label="主要功能" prop="features">
          <div class="field-block">
            <ElInput
              v-model="form.features"
              type="textarea"
              :rows="6"
              maxlength="2000"
              show-word-limit
              placeholder="每行填写一个功能点"
            />
            <div class="field-tip">每行一个功能点，前台按行展示为功能列表</div>
          </div>
        </ElFormItem>

        <ElFormItem label="联系我们" prop="contact">
          <ElInput
            v-model="form.contact"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="请输入联系说明"
          />
        </ElFormItem>

        <ElFormItem label="版权信息" prop="copyright">
          <ElInput
            v-model="form.copyright"
            maxlength="255"
            show-word-limit
            placeholder="例如 © 2026 曾哥音乐 · All Rights Reserved"
          />
        </ElFormItem>

        <ElFormItem>
          <ElButton type="primary" :loading="saving" @click="handleSave">保存配置</ElButton>
          <ElButton @click="load">重置</ElButton>
        </ElFormItem>
      </ElForm>
    </ElCard>
  </div>
</template>

<style scoped>
  .about-page {
    padding: 16px;
  }

  .about-header {
    display: flex;
    align-items: baseline;
    gap: 12px;
  }

  .about-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .about-tip {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .about-brand {
    display: flex;
    align-items: center;
    gap: 14px;
    max-width: 720px;
    padding-bottom: 18px;
    margin-bottom: 6px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }

  .brand-logo {
    display: block;
    width: 56px;
    height: 56px;
    object-fit: contain;
    border-radius: 12px;
  }

  .brand-logo--empty {
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 26px;
    color: #fff;
    background: linear-gradient(135deg, #31c27c, #1677ff);
  }

  .brand-info {
    flex: 1;
    min-width: 0;
  }

  .brand-name {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .brand-desc {
    margin-top: 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .about-form {
    max-width: 720px;
    padding-top: 16px;
  }

  .field-block {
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
