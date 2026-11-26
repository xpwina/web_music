<template>
	<view class="message-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top title="消息通知" left-show @click-back="back">
			<template #right>
				<text class="nav-action" @click="readAll">全部已读</text>
			</template>
		</nut-navbar>

		<view class="list-card">
			<view
				v-for="item in messages"
				:key="item.id"
				class="message-row"
				:class="{ 'is-unread': item.isRead !== 1 }"
				@click="onMessageClick(item)"
			>
				<view class="type-icon" :style="{ backgroundColor: typeStyle(item.type).bg }">
					<nut-icon :name="typeStyle(item.type).icon" size="18px" :custom-color="typeStyle(item.type).color"></nut-icon>
				</view>

				<view class="message-main">
					<view class="message-head">
						<text class="message-title">{{ item.title }}</text>
						<text class="message-time">{{ item.createTime }}</text>
					</view>
					<text class="message-content">{{ item.content }}</text>
				</view>

				<view v-if="item.isRead !== 1" class="unread-dot"></view>
			</view>

			<view v-if="loading" class="loading-tip">
				<text class="loading-text">加载中...</text>
			</view>
			<nut-empty v-if="!loading && messages.length === 0" description="暂无消息"></nut-empty>
		</view>
	</view>
</template>

<script setup>
	import { onReachBottom } from '@dcloudio/uni-app';
	import { onMounted, ref } from 'vue';
	import { getMyMessages, markMessageRead, markAllMessagesRead } from '@/api/music';
	import { useAuthStore } from '@/stores/auth';
	import { useThemeStore } from '@/stores/theme';

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	const messages = ref([]);
	const page = ref(1);
	const pages = ref(0);
	const loading = ref(false);

	onMounted(() => {
		// if (!authStore.token) {
		// 	uni.showToast({ title: '请先登录', icon: 'none' });
		// 	setTimeout(back, 300);
		// 	return;
		// }
		loadMessages(1);
	});

	onReachBottom(() => {
		if (loading.value || page.value >= pages.value) {
			return;
		}
		loadMessages(page.value + 1);
	});

	function back() {
		uni.navigateBack();
		// if (getCurrentPages().length > 1) {
		// 	uni.navigateBack();
		// 	return;
		// }
		// uni.reLaunch({ url: '/pages/index/index' });
	}

	function typeStyle(type) {
		const value = Number(type);
		if (value === 1) {
			return { icon: 'my', color: '#1677ff', bg: 'rgba(22, 119, 255, 0.12)' };
		}
		if (value === 2) {
			return { icon: 'del', color: '#808080', bg: 'rgba(128, 128, 128, 0.12)' };
		}
		if (value === 3) {
			return { icon: 'star', color: '#fa6419', bg: 'rgba(250, 100, 25, 0.12)' };
		}
		if (value === 4) {
			return { icon: 'heart-fill1', color: '#ee0a24', bg: 'rgba(238, 10, 36, 0.12)' };
		}
		return { icon: 'tips', color: '#31c27c', bg: 'rgba(49, 194, 124, 0.12)' };
	}

	function loadMessages(targetPage) {
		if (loading.value) {
			return;
		}
		loading.value = true;
		getMyMessages({ page: targetPage, size: 20 }, authStore.token).then(res => {
			const records = (res && res.records) || [];
			messages.value = targetPage === 1 ? records : messages.value.concat(records);
			page.value = targetPage;
			pages.value = (res && res.pages) || 0;
		}).catch(err => {
			if (targetPage === 1) {
				messages.value = [];
			}
			// uni.showToast({ title: err.message || '加载失败', icon: 'none' });
		}).finally(() => {
			loading.value = false;
		});
	}

	function onMessageClick(item) {
		if (item.isRead === 1) {
			return;
		}
		markMessageRead(item.id, authStore.token).then(() => {
			item.isRead = 1;
			messages.value = messages.value.slice();
		}).catch(() => {});
	}

	function readAll() {
		if (messages.value.every(item => item.isRead === 1)) {
			return;
		}
		markAllMessagesRead(authStore.token).then(() => {
			messages.value = messages.value.map(item => ({ ...item, isRead: 1 }));
			uni.showToast({ title: '已全部标记为已读', icon: 'none' });
		}).catch(err => {
			uni.showToast({ title: err.message || '操作失败', icon: 'none' });
		});
	}
</script>

<style scoped>
	.message-page {
		min-height: 100vh;
		padding: 12px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.nav-action {
		font-size: 13px;
		color: var(--nut-primary-color, #31c27c);
	}

	.list-card {
		padding: 4px 12px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.message-row {
		position: relative;
		display: flex;
		align-items: flex-start;
		padding: 12px 0;
	}

	.message-row + .message-row {
		border-top: 1px solid var(--app-border-color, #ebedf0);
	}

	.type-icon {
		width: 36px;
		height: 36px;
		flex-shrink: 0;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: 50%;
	}

	.message-main {
		flex: 1;
		min-width: 0;
		margin-left: 10px;
	}

	.message-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.message-title {
		font-size: 14px;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.message-time {
		flex-shrink: 0;
		margin-left: 8px;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.message-content {
		display: block;
		margin-top: 5px;
		font-size: 12px;
		line-height: 17px;
		color: var(--app-sub-text-color, #808080);
	}

	.unread-dot {
		position: absolute;
		top: 14px;
		right: 0;
		width: 7px;
		height: 7px;
		border-radius: 50%;
		background-color: #ee0a24;
	}

	.loading-tip {
		display: flex;
		justify-content: center;
		padding: 10px 0;
	}

	.loading-text {
		font-size: 12px;
		color: var(--app-sub-text-color, #808080);
	}
</style>
