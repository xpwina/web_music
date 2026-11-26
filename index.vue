<template>
	<view
		class="content"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<image class="logo" src="/static/logo.png"></image>
		<view class="text-area">
			<text class="title">{{ title }}</text>
		</view>

		<view class="theme-card">
			<view class="theme-row">
				<text class="label">主题模式</text>
				<text class="value">{{ themeStore.isDark ? '深色' : '浅色' }}</text>
			</view>
			<view class="theme-row">
				<text class="label">主色调</text>
				<view class="swatches">
					<view
						v-for="item in colors"
						:key="item.value"
						class="swatch"
						:class="{ active: themeStore.primaryColor === item.value }"
						:style="{ backgroundColor: item.value }"
						@click="themeStore.setPrimaryColor(item.value)"
					></view>
				</view>
			</view>
			<view class="actions">
				<nut-button type="primary" size="small" @click="themeStore.toggleMode()">
					{{ themeStore.isDark ? '切换到浅色' : '切换到深色' }}
				</nut-button>
				<nut-button plain type="primary" size="small" @click="themeStore.reset()">
					恢复默认
				</nut-button>
			</view>
		</view>

		<nut-button type="primary">Primary</nut-button>
	</view>
</template>

<script>
	import { useThemeStore, PRIMARY_COLORS } from '@/stores/theme'

	export default {
		data() {
			return {
				title: 'Hello'
			}
		},
		computed: {
			themeStore() {
				return useThemeStore()
			},
			colors() {
				return PRIMARY_COLORS
			}
		},
		onShow() {
			this.themeStore.applySystemTheme()
		}
	}
</script>

<style>
	.content {
		display: flex;
		flex-direction: column;
		align-items: center;
		min-height: 100vh;
		padding: 48rpx 40rpx;
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
		transition: background-color 0.3s ease, color 0.3s ease;
	}

	.logo {
		height: 200rpx;
		width: 200rpx;
		margin-top: 100rpx;
		margin-left: auto;
		margin-right: auto;
		margin-bottom: 50rpx;
	}

	.text-area {
		display: flex;
		justify-content: center;
	}

	.title {
		font-size: 36rpx;
		color: var(--app-sub-text-color, #8f8f94);
	}

	.theme-card {
		width: 100%;
		margin: 48rpx 0;
		padding: 32rpx;
		box-sizing: border-box;
		border-radius: 24rpx;
		background-color: var(--app-card-bg, #ffffff);
		border: 1rpx solid var(--app-border-color, #ebedf0);
	}

	.theme-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 28rpx;
	}

	.label {
		font-size: 28rpx;
		color: var(--app-text-color, #1a1a1a);
	}

	.value {
		font-size: 28rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.swatches {
		display: flex;
	}

	.swatch {
		width: 44rpx;
		height: 44rpx;
		margin-left: 16rpx;
		box-sizing: border-box;
		border-radius: 50%;
		border: 4rpx solid transparent;
	}

	.swatch.active {
		border-color: var(--app-text-color, #1a1a1a);
	}

	.actions {
		display: flex;
	}
</style>
