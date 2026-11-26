<template>
	<view class="about-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top title="关于" left-show @click-back="back"></nut-navbar>

		<view class="brand-card">
			<image
				v-if="siteStore.logoUrl"
				class="logo"
				:src="siteStore.logoUrl"
				mode="aspectFill"
			></image>
			<view v-else class="logo logo-empty">
				<nut-icon name="play-circle-fill" size="30px" custom-color="#ffffff"></nut-icon>
			</view>
			<text class="site-name">{{ siteStore.siteName }}</text>
			<text v-if="versionText" class="version">版本 {{ versionText }}</text>
		</view>

		<view v-if="about.intro" class="card">
			<text class="card-title">应用介绍</text>
			<text class="card-text">{{ about.intro }}</text>
		</view>

		<view v-if="features.length" class="card">
			<text class="card-title">主要功能</text>
			<view class="feature-row" v-for="item in features" :key="item">
				<view class="feature-dot"></view>
				<text class="feature-text">{{ item }}</text>
			</view>
		</view>

		<view class="card">
			<text class="card-title">联系我们</text>
			<text v-if="about.contact" class="card-text">{{ about.contact }}</text>
			<nut-button
				type="primary"
				plain
				style="width: 100%; height: 40px; margin-top: 12px;"
				@click="goHelp"
			>
				前往帮助与反馈
			</nut-button>
		</view>

		<text v-if="about.copyright" class="copyright">{{ about.copyright }}</text>

		<view v-if="siteStore.icpNumber" class="filing">
			<text class="filing-text" @click="openIcpLink">{{ siteStore.icpNumber }}</text>
		</view>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import { getAboutContent } from '@/api/music';
	import { useSiteStore } from '@/stores/site';
	import { useThemeStore } from '@/stores/theme';

	const siteStore = useSiteStore();
	const themeStore = useThemeStore();

	const about = ref({
		version: '',
		intro: '',
		features: '',
		contact: '',
		copyright: ''
	});

	const features = computed(() =>
		(about.value.features || '')
			.split('\n')
			.map(item => item.trim())
			.filter(Boolean)
	);

	const versionText = computed(() => {
		const version = (about.value.version || '').trim();
		if (!version) {
			return '';
		}
		return /^v/i.test(version) ? version : `v${version}`;
	});

	onShow(() => {
		themeStore.applySystemTheme();
		siteStore.fetchSettings();
		loadAbout();
	});

	function loadAbout() {
		getAboutContent().then(res => {
			const data = res || {};
			about.value = {
				version: data.version || '',
				intro: data.intro || '',
				features: data.features || '',
				contact: data.contact || '',
				copyright: data.copyright || ''
			};
		}).catch(() => {
			about.value = { version: '', intro: '', features: '', contact: '', copyright: '' };
		});
	}

	function back() {
		uni.navigateBack();
		// if (getCurrentPages().length > 1) {
		// 	uni.navigateBack();
		// 	return;
		// }
		// uni.reLaunch({ url: '/pages/index/index' });
	}

	function goHelp() {
		uni.navigateTo({ url: '/pages/user/help' });
	}

	function openIcpLink() {
		const link = siteStore.icpLink || 'https://beian.miit.gov.cn/';
		// #ifdef H5
		window.open(link, '_blank');
		// #endif
		// #ifndef H5
		uni.setClipboardData({
			data: link,
			success: () => uni.showToast({ title: '备案链接已复制', icon: 'none' })
		});
		// #endif
	}
</script>

<style scoped>
	.about-page {
		min-height: 100vh;
		padding: 14px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.brand-card {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding: 24px 0 20px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.logo {
		width: 64px;
		height: 64px;
		display: block;
		border-radius: 16px;
		background: linear-gradient(135deg, #31c27c, #1677ff);
	}

	.logo-empty {
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.site-name {
		margin-top: 12px;
		font-size: 18px;
		font-weight: 700;
	}

	.version {
		margin-top: 5px;
		font-size: 12px;
		color: var(--app-sub-text-color, #808080);
	}

	.card {
		margin-top: 12px;
		padding: 14px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.card-title {
		display: block;
		font-size: 15px;
		font-weight: 700;
	}

	.card-text {
		display: block;
		margin-top: 8px;
		font-size: 12px;
		line-height: 19px;
		color: var(--app-sub-text-color, #808080);
	}

	.feature-row {
		display: flex;
		align-items: center;
		margin-top: 9px;
	}

	.feature-dot {
		width: 5px;
		height: 5px;
		flex-shrink: 0;
		border-radius: 50%;
		background-color: var(--nut-primary-color, #31c27c);
	}

	.feature-text {
		margin-left: 8px;
		font-size: 12px;
		color: var(--app-sub-text-color, #808080);
	}

	.copyright {
		display: block;
		margin-top: 22px;
		text-align: center;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.filing {
		display: flex;
		justify-content: center;
		margin-top: 8px;
	}

	.filing-text {
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
		text-decoration: underline;
	}
</style>
