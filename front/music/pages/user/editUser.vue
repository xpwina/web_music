<template>
	<view
		class="edit-page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<view class="avatar-section">
			<view class="avatar-editor" @click="chooseAvatar">
				<nut-avatar size="88" bg-color="var(--app-card-bg, #ffffff)">
					<image
						v-if="form.avatar"
						class="avatar-image"
						:src="avatarUrl(form.avatar)"
						mode="aspectFill"
						@error="handleAvatarError"
					/>
					<nut-icon
						v-else
						name="my"
						size="40"
						custom-color="var(--app-sub-text-color, #808080)"
					></nut-icon>
				</nut-avatar>
				<view class="avatar-badge">编辑</view>
			</view>
			<text class="avatar-tip">点击更换头像</text>
		</view>

		<nut-form ref="formRef" :model-value="form" class="edit-form">
			<nut-form-item
				label="昵称"
				prop="nickname"
				required
				label-width="80"
				:rules="nicknameRules"
			>
				<nut-input
					v-model="form.nickname"
					placeholder="请输入昵称"
					:max-length="20"
				/>
			</nut-form-item>

			<nut-form-item label="用户名" prop="username" label-width="80">
				<view class="readonly-value">@{{ form.username }}</view>
			</nut-form-item>

			<nut-form-item label="性别" prop="gender" label-width="80">
				<view class="gender-row">
					<view
						v-for="item in genders"
						:key="item.value"
						class="gender-chip"
						:class="{ 'is-active': form.gender === item.value }"
						@click="form.gender = item.value"
					>
						{{ item.label }}
					</view>
				</view>
			</nut-form-item>

			<!-- <nut-form-item label="生日" prop="birthday" label-width="80">
				<picker
					class="picker-wrap"
					mode="date"
					:value="form.birthday || defaultBirthday"
					@change="onBirthdayChange"
				>
					<view
						class="picker-value"
						:class="{ 'is-placeholder': !form.birthday }"
					>
						{{ form.birthday || '请选择生日' }}
					</view>
				</picker>
			</nut-form-item> -->

			<nut-form-item label="个性签名" prop="signature" label-width="80">
				<nut-textarea
					v-model="form.signature"
					placeholder="介绍一下自己"
					:max-length="60"
					limit-show
				/>
			</nut-form-item>
		</nut-form>

		<view class="save-bar">
			<nut-button type="primary" block :loading="saving" @click="save">
				保存
			</nut-button>
		</view>

		<AvatarCropper
			v-model="cropVisible"
			:src="cropSrc"
			title="裁剪头像"
			@confirm="onCropConfirm"
		></AvatarCropper>
	</view>
</template>

<script setup>
	import { reactive, ref } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
	import { useThemeStore } from '@/stores/theme'
	import { useUserStore } from '@/stores/user'
	import { useAuthStore } from '@/stores/auth'
	import { BASE_URL } from '@/api/api'
	import { updateMyProfile, uploadUserAvatar } from '@/api/music'
	import AvatarCropper from '@/components/AvatarCropper.vue'

	const GENDER_BY_SEX = { 0: 'secret', 1: 'male', 2: 'female' }
	const SEX_BY_GENDER = { secret: 0, male: 1, female: 2 }

	const themeStore = useThemeStore()
	const userStore = useUserStore()
	const authStore = useAuthStore()

	const formRef = ref(null)
	const saving = ref(false)
	const cropVisible = ref(false)
	const cropSrc = ref('')

	const form = reactive({
		username: userStore.username,
		nickname: userStore.nickname,
		avatar: userStore.avatar,
		gender: userStore.gender,
		signature: userStore.signature
	})

	const genders = [
		{ label: '男', value: 'male' },
		{ label: '女', value: 'female' },
		{ label: '保密', value: 'secret' }
	]

	const nicknameRules = [
		{ required: true, message: '请输入昵称' },
		{
			validator: value => String(value || '').trim().length > 0,
			message: '昵称不能为空'
		}
	]

	onShow(() => {
		themeStore.applySystemTheme()
		if (!authStore.token) {
			uni.showToast({ title: '请先登录', icon: 'none' })
			setTimeout(() => uni.navigateBack(), 300)
			return
		}
		userStore.fetchProfile().then(data => {
			if (data) {
				fillForm(data)
			}
		}).catch(() => {})
	})

	function fillForm(data) {
		form.username = authStore.username || userStore.username
		form.nickname = data.nickname || ''
		form.avatar = data.avatar || ''
		form.gender = GENDER_BY_SEX[Number(data.sex)] || 'secret'
		form.signature = data.signature || ''
	}

	function avatarUrl(avatar) {
		if (!avatar) {
			return ''
		}
		return /^https?:\/\//.test(avatar) ? avatar : BASE_URL + avatar
	}

	function chooseAvatar() {
		if (!authStore.token) {
			uni.showToast({ title: '请先登录', icon: 'none' })
			return
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: (res) => {
				const paths = res.tempFilePaths
				if (!paths || !paths.length) {
					return
				}
				cropSrc.value = paths[0]
				cropVisible.value = true
			}
		})
	}

	function onCropConfirm(filePath) {
		uni.showLoading({ title: '上传中' })
		uploadUserAvatar(filePath, authStore.token).then(url => {
			form.avatar = url
		}).catch(err => {
			uni.showToast({ title: err.message || '头像上传失败', icon: 'none' })
		}).finally(() => {
			uni.hideLoading()
		})
	}

	function handleAvatarError() {
		form.avatar = ''
	}

	function isPersistedAvatar(value) {
		return typeof value === 'string'
			&& (/^https?:\/\//.test(value) || value.startsWith('/files/'))
	}

	async function save() {
		const nickname = String(form.nickname || '').trim()
		if (!nickname) {
			uni.showToast({ title: '请输入昵称', icon: 'none' })
			return
		}

		if (formRef.value) {
			const result = await formRef.value.validate()
			if (!result.valid) {
				const message = result.errors && result.errors.length
					? result.errors[0].message
					: '请检查表单'
				uni.showToast({ title: message, icon: 'none' })
				return
			}
		}

		const payload = {
			nickname,
			sex: SEX_BY_GENDER[form.gender] || 0,
			signature: String(form.signature || '').trim()
		}
		if (isPersistedAvatar(form.avatar)) {
			payload.avatar = form.avatar
		}

		saving.value = true
		updateMyProfile(payload, authStore.token).then(res => {
			userStore.applyProfile(res, authStore)
			uni.showToast({ title: '保存成功', icon: 'success' })
			setTimeout(() => {
				saving.value = false
				uni.navigateBack()
			}, 500)
		}).catch(err => {
			saving.value = false
			uni.showToast({ title: err.message || '保存失败', icon: 'none' })
		})
	}
</script>

<style scoped>
	.edit-page {
		min-height: 100vh;
		padding: 24rpx 24rpx calc(180rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.avatar-section {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding: 24rpx 0 40rpx;
	}

	.avatar-editor {
		position: relative;
	}

	.avatar-badge {
		position: absolute;
		right: -8rpx;
		bottom: -4rpx;
		padding: 4rpx 14rpx;
		border: 2rpx solid var(--app-card-bg, #ffffff);
		border-radius: 20rpx;
		background-color: var(--nut-primary-color, #fa2c19);
		color: #ffffff;
		font-size: 20rpx;
	}

	.avatar-tip {
		margin-top: 16rpx;
		font-size: 22rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.avatar-image {
		display: block;
		width: 100%;
		height: 100%;
	}

	.edit-form {
		overflow: hidden;
		border-radius: 24rpx;
	}

	.readonly-value {
		font-size: 28rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.gender-row {
		display: flex;
		align-items: center;
	}

	.gender-chip {
		margin-left: 16rpx;
		padding: 8rpx 28rpx;
		border: 1rpx solid var(--app-border-color, #ebedf0);
		border-radius: 999rpx;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-sub-text-color, #808080);
		font-size: 24rpx;
	}

	.gender-chip:first-child {
		margin-left: 0;
	}

	.gender-chip.is-active {
		border-color: var(--nut-primary-color, #fa2c19);
		background-color: var(--nut-primary-color, #fa2c19);
		color: #ffffff;
	}

	.picker-wrap {
		width: 100%;
	}

	.picker-value {
		font-size: 28rpx;
		color: var(--app-text-color, #1a1a1a);
	}

	.picker-value.is-placeholder {
		color: var(--app-sub-text-color, #808080);
	}

	.save-bar {
		position: fixed;
		right: 0;
		bottom: 0;
		left: 0;
		z-index: 10;
		padding: 20rpx 24rpx calc(20rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
		border-top: 1rpx solid var(--app-border-color, #ebedf0);
		background-color: var(--app-bg, #f7f8fa);
	}
</style>
