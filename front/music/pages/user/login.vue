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
			<text class="brand-subtitle">登录后同步收藏、歌单和播放记录</text>
		</view>

		<view class="auth-card">
			<nut-form ref="formRef" :model-value="form" :rules="rules">
				<nut-form-item label="用户名" prop="username" label-width="72">
					<nut-input
						v-model="form.username"
						placeholder="请输入用户名"
						clearable
					/>
				</nut-form-item>
				<nut-form-item label="密码" prop="password" label-width="72">
					<nut-input
						v-model="form.password"
						type="password"
						placeholder="请输入密码"
					/>
				</nut-form-item>
			</nut-form>

			<nut-button
				type="primary"
				block
				:loading="loading"
				@click="handleLogin"
			>
				登录
			</nut-button>

			<view class="switch-link">
				<text>还没有账号？</text>
				<text class="link" @click="goRegister">立即注册</text>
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
		password: ''
	})

	const rules = {
		username: [
			{ required: true, message: '请输入用户名' }
		],
		password: [
			{ required: true, message: '请输入密码' }
		]
	}

	onShow(() => {
		themeStore.applySystemTheme()
	})

	async function handleLogin() {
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
			const data = await authStore.login({
				username: form.username.trim(),
				password: form.password
			})
			userStore.updateProfile({
				username: data.username,
				nickname: data.nickname || data.username
			})
			uni.showToast({ title: '登录成功', icon: 'success' })
			setTimeout(() => {
				uni.redirectTo({
					url: '/pages/index/index'
				})
			}, 500)

			// setTimeout(goBack, 500)
		} catch (error) {
			loading.value = false
			uni.showToast({
				title: error.message || '登录失败',
				icon: 'none'
			})
		}
	}

	function goRegister() {
		uni.navigateTo({
			url: '/pages/user/register'
		})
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
		padding: 80rpx 48rpx calc(48rpx + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.brand {
		display: flex;
		flex-direction: column;
		align-items: center;
		margin-bottom: 56rpx;
	}

	.brand-logo {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 140rpx;
		height: 140rpx;
		border-radius: 50%;
		background: linear-gradient(135deg, var(--nut-primary-color, #fa2c19), #7c5cff);
		box-shadow: 0 18rpx 40rpx rgba(0, 0, 0, 0.2);
	}

	.brand-icon {
		font-size: 60rpx;
		color: #ffffff;
	}

	.brand-title {
		margin-top: 28rpx;
		font-size: 44rpx;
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
