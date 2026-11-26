<template>
	<view
		class="auth-page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<view class="brand">
			<image v-if="siteStore.logoUrl" style="width: 65px;height: 65px;" :src="siteStore.logoUrl" mode="aspectFill"></image>

			<view v-else class="brand-logo">
				<text class="iconfont icon-bofang brand-icon"></text>
			</view>
			<text class="brand-title">{{ siteStore.siteName }}</text>
			<text class="brand-subtitle">注册后即可收藏歌曲、创建歌单</text>
		</view>

		<view class="auth-card">
			<nut-form ref="formRef" :model-value="form" :rules="rules">
				<nut-form-item label="用户名" prop="username" label-width="88">
					<nut-input
						v-model="form.username"
						placeholder="3-32 位字母、数字或下划线"
						clearable
						:max-length="32"
					/>
				</nut-form-item>
				<nut-form-item label="昵称" prop="nickname" label-width="88">
					<nut-input
						v-model="form.nickname"
						placeholder="选填"
						clearable
						:max-length="32"
					/>
				</nut-form-item>
				<nut-form-item label="密码" prop="password" label-width="88">
					<nut-input
						v-model="form.password"
						type="password"
						placeholder="至少 6 位"
					/>
				</nut-form-item>
				<nut-form-item label="确认密码" prop="confirmPassword" label-width="88">
					<nut-input
						v-model="form.confirmPassword"
						type="password"
						placeholder="请再次输入密码"
					/>
				</nut-form-item>
			</nut-form>

			<nut-button
				type="primary"
				block
				:loading="loading"
				@click="handleRegister"
			>
				注册并登录
			</nut-button>

			<view class="switch-link">
				<text>已有账号？</text>
				<text class="link" @click="goLogin">去登录</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { reactive, ref } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
	import { useThemeStore } from '@/stores/theme'
	import { useUserStore } from '@/stores/user'
	import { useAuthStore } from '@/stores/auth'
	import { useSiteStore } from '@/stores/site'

	const themeStore = useThemeStore()
	const userStore = useUserStore()
	const authStore = useAuthStore()
	const siteStore = useSiteStore()

	const formRef = ref(null)
	const loading = ref(false)

	const form = reactive({
		username: '',
		nickname: '',
		password: '',
		confirmPassword: ''
	})

	const rules = {
		username: [
			{ required: true, message: '请输入用户名' },
			{
				regex: /^[a-zA-Z0-9_]{3,32}$/,
				message: '用户名需为 3-32 位字母、数字或下划线'
			}
		],
		password: [
			{ required: true, message: '请输入密码' },
			{
				validator: value => String(value || '').length >= 6,
				message: '密码至少 6 位'
			},
			{
				validator: value => String(value || '').length <= 64,
				message: '密码不能超过 64 位'
			}
		],
		confirmPassword: [
			{ required: true, message: '请再次输入密码' },
			{
				validator: value => value === form.password,
				message: '两次输入的密码不一致'
			}
		]
	}

	onShow(() => {
		themeStore.applySystemTheme()
	})

	async function handleRegister() {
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

		loading.value = true
		try {
			const data = await authStore.register({
				username: form.username.trim(),
				password: form.password,
				nickname: form.nickname.trim()
			})
			userStore.updateProfile({
				username: data.username,
				nickname: data.nickname || data.username
			})
			uni.showToast({ title: '注册成功', icon: 'success' })
			setTimeout(goBack, 500)
		} catch (error) {
			loading.value = false
			uni.showToast({
				title: error.message || '注册失败',
				icon: 'none'
			})
		}
	}

	function goLogin() {
		uni.redirectTo({ url: '/pages/user/login' })
		// uni.navigateBack({
		// 	fail: () => {
		// 		uni.redirectTo({ url: '/pages/user/login' })
		// 	}
		// })
	}

	function goBack() {
		uni.navigateBack({
			fail: () => {
				uni.reLaunch({ url: '/pages/index/index' })
			}
		})
	}
</script>

<style scoped>
	.auth-page {
		min-height: calc(100vh - 44px);
		padding: 60rpx 48rpx calc(48rpx + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.brand {
		display: flex;
		flex-direction: column;
		align-items: center;
		margin-bottom: 48rpx;
	}

	.brand-logo {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 120rpx;
		height: 120rpx;
		border-radius: 50%;
		background: linear-gradient(135deg, var(--nut-primary-color, #fa2c19), #7c5cff);
		box-shadow: 0 18rpx 40rpx rgba(0, 0, 0, 0.2);
	}

	.brand-icon {
		font-size: 52rpx;
		color: #ffffff;
	}

	.brand-title {
		margin-top: 24rpx;
		font-size: 40rpx;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.brand-subtitle {
		margin-top: 12rpx;
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.auth-card {
		padding: 16rpx 24rpx 32rpx;
		border: 1rpx solid var(--app-border-color, #ebedf0);
		border-radius: 28rpx;
		background-color: var(--app-card-bg, #ffffff);
	}

	.switch-link {
		display: flex;
		justify-content: center;
		margin-top: 28rpx;
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.link {
		margin-left: 8rpx;
		color: var(--nut-primary-color, #fa2c19);
	}
</style>
