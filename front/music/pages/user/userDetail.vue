<template>
	<view class="user-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top title="用户主页" left-show @click-back="back"></nut-navbar>

		<view class="profile-card">
			<view class="profile-row">
				<view class="avatar-box">
					<image
						v-if="user.avatar"
						class="avatar"
						:src="avatarUrl(user.avatar)"
						mode="aspectFill"
					></image>
					<view v-else class="avatar avatar-empty">
						<nut-icon name="my" size="32px"></nut-icon>
					</view>
				</view>

				<view class="profile-info">
					<view class="name-row">
						<text class="nickname">{{ user.nickname || '用户' }}</text>
						<view class="sex-tag" :style="{ backgroundColor: sexInfo.bg, color: sexInfo.color }">
							<nut-icon :name="sexInfo.icon" size="11px" :custom-color="sexInfo.color"></nut-icon>
							<text class="sex-text">{{ sexInfo.label }}</text>
						</view>
					</view>
					<text class="signature">{{ user.signature || '这个人很懒，什么都没写' }}</text>
				</view>
			</view>

			<view class="stats-row">
				<view class="stat-item">
					<text class="stat-value">{{ user.followingCount || 0 }}</text>
					<text class="stat-label">关注</text>
				</view>
				<view class="stat-item">
					<text class="stat-value">{{ user.followerCount || 0 }}</text>
					<text class="stat-label">粉丝</text>
				</view>
				<view class="follow-box">
					<nut-button
						v-if="!user.isSelf"
						:type="user.isFollowing ? 'default' : 'primary'"
						size="small"
						shape="round"
						style="min-width: 96px;"
						:loading="followLoading"
						@click="toggleFollow"
					>
						{{ user.isFollowing ? '已关注' : '关注' }}
					</nut-button>
				</view>
			</view>
		</view>

		<view class="tabs-row">
			<view
				class="tab-item"
				:class="{ 'is-active': activeTab === 0 }"
				@click="switchTab(0)"
			>
				<text class="tab-text">创建的歌单</text>
			</view>
			<view
				class="tab-item"
				:class="{ 'is-active': activeTab === 1 }"
				@click="switchTab(1)"
			>
				<text class="tab-text">收藏的歌单</text>
			</view>
		</view>

		<view class="list-card">
			<MusicGroupListItemVue
				v-for="item in songLists"
				:key="item.id"
				:item="item"
			></MusicGroupListItemVue>
			<view v-if="loading" class="loading-tip">
				<text class="loading-text">加载中...</text>
			</view>
			<nut-empty
				v-if="!loading && songLists.length === 0"
				:description="activeTab === 0 ? '还没有创建歌单' : '还没有收藏歌单'"
			></nut-empty>
		</view>
	</view>
</template>

<script setup>
	import { onLoad, onReachBottom } from '@dcloudio/uni-app';
	import { computed, onMounted, ref } from 'vue';
	import MusicGroupListItemVue from '@/components/MusicGroupListItem.vue';
	import { BASE_URL } from '@/api/api';
	import {
		getUserDetail,
		getUserSongLists,
		getUserCollectedSongLists,
		followUser,
		unfollowUser
	} from '@/api/music';
	import { useAuthStore } from '@/stores/auth';
	import { useThemeStore } from '@/stores/theme';

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	const userId = ref(0);
	const user = ref({});
	const followLoading = ref(false);

	const activeTab = ref(0);
	const songLists = ref([]);
	const page = ref(1);
	const pages = ref(0);
	const loading = ref(false);

	const sexInfo = computed(() => {
		const sex = Number(user.value.sex);
		if (sex === 1) {
			return { label: '男', icon: 'my', color: '#1677ff', bg: 'rgba(22, 119, 255, 0.12)' };
		}
		if (sex === 2) {
			return { label: '女', icon: 'my', color: '#ee0a24', bg: 'rgba(238, 10, 36, 0.12)' };
		}
		return { label: '保密', icon: 'my', color: '#808080', bg: 'rgba(128, 128, 128, 0.12)' };
	});

	onLoad((e) => {
		userId.value = Number(e && e.id) || 0;
	});

	onMounted(() => {
		if (!userId.value) {
			toast('用户不存在');
			setTimeout(back, 300);
			return;
		}
		loadUser();
		loadSongLists(1);
	});

	onReachBottom(() => {
		if (loading.value || page.value >= pages.value) {
			return;
		}
		loadSongLists(page.value + 1);
	});

	function toast(title) {
		uni.showToast({ title, icon: 'none' });
	}

	function back() {
		if (getCurrentPages().length > 1) {
			uni.navigateBack();
			return;
		}
		uni.reLaunch({ url: '/pages/index/index' });
	}

	function avatarUrl(avatar) {
		if (!avatar) {
			return '';
		}
		return /^https?:\/\//.test(avatar) ? avatar : BASE_URL + avatar;
	}

	function loadUser() {
		getUserDetail(userId.value, authStore.token).then(res => {
			user.value = res || {};
		}).catch(err => {
			toast(err.message || '用户不存在');
			setTimeout(back, 300);
		});
	}

	function loadSongLists(targetPage) {
		if (loading.value) {
			return;
		}
		loading.value = true;
		const fetcher = activeTab.value === 0 ? getUserSongLists : getUserCollectedSongLists;
		fetcher(userId.value, { page: targetPage, size: 10 }).then(res => {
			const records = (res && res.records) || [];
			songLists.value = targetPage === 1 ? records : songLists.value.concat(records);
			page.value = targetPage;
			pages.value = (res && res.pages) || 0;
		}).catch(() => {
			if (targetPage === 1) {
				songLists.value = [];
			}
		}).finally(() => {
			loading.value = false;
		});
	}

	function switchTab(index) {
		if (activeTab.value === index) {
			return;
		}
		activeTab.value = index;
		songLists.value = [];
		page.value = 1;
		pages.value = 0;
		loadSongLists(1);
	}

	function toggleFollow() {
		if (!authStore.token) {
			toast('请先登录');
			setTimeout(() => {
				uni.navigateTo({ url: '/pages/user/login' });
			}, 300);
			return;
		}
		if (user.value.isSelf) {
			return;
		}
		if (followLoading.value) {
			return;
		}
		const following = !!user.value.isFollowing;
		followLoading.value = true;
		const action = following ? unfollowUser : followUser;
		action(userId.value, authStore.token).then(() => {
			const count = (Number(user.value.followerCount) || 0) + (following ? -1 : 1);
			user.value = {
				...user.value,
				isFollowing: !following,
				followerCount: Math.max(count, 0)
			};
			toast(following ? '已取消关注' : '关注成功');
		}).catch(err => {
			toast(err.message || '操作失败');
		}).finally(() => {
			followLoading.value = false;
		});
	}
</script>

<style scoped>
	.user-page {
		min-height: 100vh;
		padding: 12px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.profile-card {
		padding: 16px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.profile-row {
		display: flex;
		align-items: center;
	}

	.avatar-box {
		flex-shrink: 0;
	}

	.avatar {
		width: 72px;
		height: 72px;
		border-radius: 50%;
		display: block;
		background-color: var(--app-bg, #f7f8fa);
	}

	.avatar-empty {
		display: flex;
		align-items: center;
		justify-content: center;
		color: var(--app-sub-text-color, #808080);
	}

	.profile-info {
		flex: 1;
		min-width: 0;
		margin-left: 14px;
	}

	.name-row {
		display: flex;
		align-items: center;
	}

	.nickname {
		max-width: 160px;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		font-size: 18px;
		font-weight: 700;
		margin-right: 8px;
	}

	.sex-tag {
		display: flex;
		align-items: center;
		padding: 1px 7px;
		border-radius: 9px;
	}

	.sex-text {
		margin-left: 2px;
		font-size: 10px;
	}

	.signature {
		display: block;
		margin-top: 7px;
		font-size: 12px;
		line-height: 17px;
		color: var(--app-sub-text-color, #808080);
	}

	.stats-row {
		display: flex;
		align-items: center;
		margin-top: 14px;
		padding-top: 12px;
		border-top: 1px solid var(--app-border-color, #ebedf0);
	}

	.stat-item {
		display: flex;
		flex-direction: column;
		align-items: center;
		min-width: 56px;
		margin-right: 12px;
	}

	.stat-value {
		font-size: 16px;
		font-weight: 700;
	}

	.stat-label {
		margin-top: 2px;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.follow-box {
		margin-left: auto;
	}

	.tabs-row {
		display: flex;
		align-items: center;
		margin-top: 14px;
		padding: 4px;
		border-radius: 10px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.tab-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		height: 34px;
		border-radius: 8px;
	}

	.tab-item.is-active {
		background-color: var(--nut-primary-color, #31c27c);
	}

	.tab-text {
		font-size: 13px;
		color: var(--app-text-color, #1a1a1a);
	}

	.tab-item.is-active .tab-text {
		color: #ffffff;
		font-weight: 700;
	}

	.list-card {
		margin-top: 10px;
		padding: 4px 12px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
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
