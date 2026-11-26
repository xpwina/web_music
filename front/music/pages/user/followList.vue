<template>
	<view class="follow-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top :title="title" left-show @click-back="back"></nut-navbar>

		<view class="list-card">
			<view
				v-for="item in users"
				:key="item.id"
				class="user-row"
				@click="openUser(item)"
			>
				<image
					v-if="item.avatar"
					class="avatar"
					:src="avatarUrl(item.avatar)"
					mode="aspectFill"
				></image>
				<view v-else class="avatar avatar-empty">
					<nut-icon name="my" size="22px"></nut-icon>
				</view>

				<view class="info">
					<text class="nickname">{{ item.nickname }}</text>
					<text class="signature">{{ item.signature || '这个人很懒，什么都没写' }}</text>
				</view>

				<nut-button
					v-if="item.id !== authStore.userId"
					size="small"
					shape="round"
					:type="item.isFollowing ? 'default' : 'primary'"
					class="follow-btn"
					@click.stop="toggleFollow(item)"
				>
					{{ item.isFollowing ? '已关注' : '关注' }}
				</nut-button>
			</view>

			<view v-if="loading" class="loading-tip">
				<text class="loading-text">加载中...</text>
			</view>
			<nut-empty
				v-if="!loading && users.length === 0"
				:description="emptyText"
			></nut-empty>
		</view>
	</view>
</template>

<script setup>
	import { onLoad, onReachBottom } from '@dcloudio/uni-app';
	import { computed, onMounted, ref } from 'vue';
	import { BASE_URL } from '@/api/api';
	import { getMyFollowingUsers, getMyFollowerUsers, followUser, unfollowUser } from '@/api/music';
	import { useAuthStore } from '@/stores/auth';
	import { useThemeStore } from '@/stores/theme';

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	const type = ref('following');
	const users = ref([]);
	const page = ref(1);
	const pages = ref(0);
	const loading = ref(false);

	const title = computed(() => (type.value === 'followers' ? '粉丝' : '关注'));
	const emptyText = computed(() => (type.value === 'followers' ? '还没有粉丝' : '还没有关注用户'));

	onLoad((e) => {
		if (e && e.type === 'followers') {
			type.value = 'followers';
		}
	});

	onMounted(() => {
		// if (!authStore.token) {
		// 	uni.showToast({ title: '请先登录', icon: 'none' });
		// 	setTimeout(back, 300);
		// 	return;
		// }
		loadUsers(1);
	});

	onReachBottom(() => {
		if (loading.value || page.value >= pages.value) {
			return;
		}
		loadUsers(page.value + 1);
	});

	function toast(title) {
		uni.showToast({ title, icon: 'none' });
	}

	function back() {
		uni.navigateBack();
		// if (getCurrentPages().length > 1) {
		// 	uni.navigateBack();
		// 	return;
		// }
		// uni.reLaunch({ url: '/pages/index/index' });
	}

	function avatarUrl(avatar) {
		if (!avatar) {
			return '';
		}
		return /^https?:\/\//.test(avatar) ? avatar : BASE_URL + avatar;
	}

	function loadUsers(targetPage) {
		if (loading.value) {
			return;
		}
		loading.value = true;
		const fetcher = type.value === 'followers' ? getMyFollowerUsers : getMyFollowingUsers;
		fetcher({ page: targetPage, size: 20 }, authStore.token).then(res => {
			const records = (res && res.records) || [];
			users.value = targetPage === 1 ? records : users.value.concat(records);
			page.value = targetPage;
			pages.value = (res && res.pages) || 0;
		}).catch(err => {
			if (targetPage === 1) {
				users.value = [];
			}
			// toast(err.message || '加载失败');
		}).finally(() => {
			loading.value = false;
		});
	}

	function openUser(item) {
		uni.navigateTo({
			url: '/pages/user/userDetail?id=' + item.id
		});
	}

	function toggleFollow(item) {
		const following = !!item.isFollowing;
		const action = following ? unfollowUser : followUser;
		action(item.id, authStore.token).then(() => {
			if (type.value === 'following' && following) {
				// 我关注的列表取消关注后移除该用户
				users.value = users.value.filter(user => user.id !== item.id);
				return;
			}
			item.isFollowing = !following;
			users.value = users.value.slice();
			toast(following ? '已取消关注' : '关注成功');
		}).catch(err => toast(err.message || '操作失败'));
	}
</script>

<style scoped>
	.follow-page {
		min-height: 100vh;
		padding: 12px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.list-card {
		padding: 4px 12px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.user-row {
		display: flex;
		align-items: center;
		padding: 12px 0;
	}

	.user-row + .user-row {
		border-top: 1px solid var(--app-border-color, #ebedf0);
	}

	.avatar {
		width: 48px;
		height: 48px;
		flex-shrink: 0;
		display: block;
		border-radius: 50%;
		background-color: var(--app-bg, #f7f8fa);
	}

	.avatar-empty {
		display: flex;
		align-items: center;
		justify-content: center;
		color: var(--app-sub-text-color, #808080);
	}

	.info {
		flex: 1;
		min-width: 0;
		margin-left: 12px;
		display: flex;
		flex-direction: column;
	}

	.nickname {
		max-width: 170px;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		font-size: 15px;
		font-weight: 700;
	}

	.signature {
		margin-top: 5px;
		max-width: 190px;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		font-size: 12px;
		color: var(--app-sub-text-color, #808080);
	}

	.follow-btn {
		flex-shrink: 0;
		margin-left: 10px;
		min-width: 72px;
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
