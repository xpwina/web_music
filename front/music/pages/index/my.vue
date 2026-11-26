<template>
	<view
		class="my-page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<view class="profile-card" @click="goEditProfile">
			<view class="avatar-ring">
				<nut-avatar size="72" bg-color="rgba(255, 255, 255, 0.2)">
					<image
						v-if="userStore.avatar"
						class="avatar-image"
						:src="avatarUrl(userStore.avatar)"
						mode="aspectFill"
						@error="handleAvatarError"
					/>
					<nut-icon v-else name="my" custom-color="#fff" size="36"></nut-icon>
				</nut-avatar>
			</view>

			<view class="profile-info">
				<view class="name-row">
					<text class="nickname">
						{{ authStore.isLoggedIn ? (authStore.nickname || userStore.nickname) : '点击登录' }}
					</text>
					<!-- <view class="vip-wrap">
						<nut-tag custom-color="rgba(255, 255, 255, 0.25)" text-color="#fff" round>
							VIP
						</nut-tag>
					</view> -->
				</view>
				<text class="signature">
					{{ authStore.isLoggedIn ? (userStore.signature || '这个人很懒，什么都没写') : '登录后同步你的音乐资料' }}
				</text>
			</view>

			<nut-icon name="right" custom-color="rgba(255, 255, 255, 0.7)" size="16"></nut-icon>
		</view>

		<view class="stats-card">
			<view @click="autoJump(item)" v-for="item in stats" :key="item.label" class="stat-item">
				<text class="stat-value">{{ item.value }}</text>
				<text class="stat-label">{{ item.label }}</text>
			</view>
		</view>

		<nut-cell-group class="menu-group" title="我的音乐">
			<nut-cell
				icon="tips"
				title="消息通知"
				:desc="unreadMessageCount > 0 ? `${unreadMessageCount} 条未读` : '暂无未读'"
				is-link
				@click="jumpMessages()"
			/>
			<nut-cell
				icon="star"
				title="我的收藏"
				:desc="`${userCountInfo.collectedSongCount || 0} 首`"
				is-link
				@click="jumpMyCollect()"
			/>
			<nut-cell
				icon="clock"
				title="最近播放"
				:desc="`${userCountInfo.recentPlayCount || 0} 首`"
				is-link
				@click="jumpRecentPlay()"
			/>
			<nut-cell
				icon="date"
				title="收藏歌单"
				:desc="`${userCountInfo.collectedSongListCount || 0} 个`"
				is-link
				@click="jumpCollectMusicGroup()"
			/>
		</nut-cell-group>

		<nut-cell-group class="menu-group" title="设置">
			<nut-cell icon="notice" title="深色模式">
				<template #link>
					<nut-switch :model-value="themeStore.isDark" @change="handleThemeChange" />
				</template>
			</nut-cell>
			<nut-cell icon="star" title="主题色">
				<template #link>
					<view class="color-row">
						<view
							v-for="color in colors"
							:key="color.value"
							class="color-dot"
							:class="{ 'is-active': themeStore.primaryColor === color.value }"
							:style="{ backgroundColor: color.value }"
							@click="themeStore.setPrimaryColor(color.value)"
						></view>
					</view>
				</template>
			</nut-cell>
			<nut-cell
				icon="service"
				title="帮助与反馈"
				is-link
				@click="jumpHelp()"
			/>
			<nut-cell
				icon="setting"
				title="关于"
				desc="v1.0.0"
				is-link
				@click="jumpAbout()"
			/>
			<nut-cell
				v-if="authStore.isLoggedIn"
				title="退出登录"
				is-link
				@click="handleLogout"
			/>
		</nut-cell-group>
	</view>
</template>

<script setup>
	import { useThemeStore, PRIMARY_COLORS } from '@/stores/theme';
	import { useUserStore } from '@/stores/user';
	import { useAuthStore } from '@/stores/auth';
	import { onShow } from '@dcloudio/uni-app';
	import { computed, ref } from 'vue';
	import { BASE_URL } from '@/api/api';
	import { getMyUnreadMessageCount } from '@/api/music';

	const themeStore = useThemeStore();
	const userStore = useUserStore();
	const authStore = useAuthStore();

	function avatarUrl(avatar) {
		if (!avatar) {
			return '';
		}
		return /^https?:\/\//.test(avatar) ? avatar : BASE_URL + avatar;
	}

	function emptyCountInfo() {
		return {
			id: 0,
			nickname: '',
			followerCount: 0,
			followingCount: 0,
			collectedSongCount: 0,
			songListCount: 0,
			recentPlayCount: 0,
			collectedSongListCount: 0,
			isSelf: false,
			isFollowing: false
		};
	}

	const userCountInfo = ref(emptyCountInfo());
	const unreadMessageCount = ref(0);

	function loadCountInfo() {
		if (!authStore.token) {
			userCountInfo.value = emptyCountInfo();
			unreadMessageCount.value = 0;
			return;
		}
		// 复用 user store 的资料请求，避免重复调用 /api/user/profile
		userStore.fetchProfile().then(res => {
			userCountInfo.value = { ...emptyCountInfo(), ...(res || {}) };
		}).catch(() => {
			userCountInfo.value = emptyCountInfo();
		});
		getMyUnreadMessageCount(authStore.token).then(count => {
			unreadMessageCount.value = Number(count) || 0;
		}).catch(() => {
			unreadMessageCount.value = 0;
		});
	}

	onShow(() => {
		loadCountInfo();
	})

	const colors = PRIMARY_COLORS

	const stats = computed(() => [
		{ label: '关注', value: userCountInfo.value.followingCount || 0 },
		{ label: '粉丝', value: userCountInfo.value.followerCount || 0 },
		{ label: '收藏', value: userCountInfo.value.collectedSongCount || 0 },
		{ label: '歌单', value: userCountInfo.value.songListCount || 0 }
	])

	function handleThemeChange(value) {
		themeStore.setMode(value ? 'dark' : 'light')
	}

	function goEditProfile() {
		uni.navigateTo({
			url: authStore.isLoggedIn ? '/pages/user/editUser' : '/pages/user/login'
		})
	}

	function autoJump(item){
		if(item.label == '关注' || item.label == '粉丝'){
			// if (!authStore.token) {
			// 	uni.showToast({ title: '请先登录', icon: 'none' })
			// 	return
			// }
			uni.navigateTo({
				url: '/pages/user/followList?type=' + (item.label == '关注' ? 'following' : 'followers')
			})
			return
		}

		if(item.label == '收藏'){
			jumpMyCollect();
		}

		if(item.label == '歌单'){
			jumpSelfMusicGroup();
		}
	}

	function handleAvatarError() {
		userStore.updateProfile({ avatar: '' })
	}

	function handleLogout() {
		uni.showModal({
			title: '退出登录',
			content: '确定要退出当前账号吗？',
			success: (res) => {
				if (res.confirm) {
					authStore.logout()
					userStore.reset()
					userCountInfo.value = emptyCountInfo()
					unreadMessageCount.value = 0
					uni.showToast({ title: '已退出登录', icon: 'none' })
				}
			}
		})
	}

	function jumpHelp(){
		uni.navigateTo({
			url: '/pages/user/help'
		})
	}

	function jumpAbout(){
		uni.navigateTo({
			url: '/pages/user/about'
		})
	}

	function jumpMyCollect(){
		uni.navigateTo({
			url: '/pages/music/musicPage?title=我的收藏&type=my_song'
		})
	}

	function jumpCollectMusicGroup(){
		uni.navigateTo({
			url: '/pages/music/musicGroupPage?title=收藏歌单&type=collect_music_group'
		})
	}

	function jumpSelfMusicGroup(){
		uni.navigateTo({
			url: '/pages/music/musicGroupPage?title=我的歌单&type=self_music_group'
		})
	}

	function jumpRecentPlay(){
		// if(authStore.token == ''){
		// 	uni.showToast({
		// 		icon: 'none',
		// 		title: '请先登录'
		// 	})
		// 	return;
		// }

		uni.navigateTo({
			url: '/pages/music/musicPage?title=最近播放&type=recent_play'
		})
	}

	function jumpMessages(){
		// if (!authStore.token) {
		// 	uni.showToast({ title: '请先登录', icon: 'none' })
		// 	return;
		// }
		uni.navigateTo({
			url: '/pages/user/messages'
		})
	}
</script>

<style scoped>
	.my-page {
		min-height: 100vh;
		padding: calc(var(--status-bar-height, 0px) + env(safe-area-inset-top, 0px) + 12px) 12px 10px;
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.profile-card {
		display: flex;
		align-items: center;
		padding: 16px;
		border-radius: 16px;
		background:
			radial-gradient(circle at 100% 0%, rgba(255, 255, 255, 0.35), transparent 45%),
			linear-gradient(135deg, var(--nut-primary-color, #fa2c19), #2b1b4d);
		box-shadow: 0 9px 20px rgba(0, 0, 0, 0.18);
	}

	.avatar-ring {
		flex-shrink: 0;
		padding: 2px;
		border-radius: 50%;
		background: rgba(255, 255, 255, 0.35);
		box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
	}

	.avatar-image {
		display: block;
		width: 100%;
		height: 100%;
	}

	.profile-info {
		flex: 1;
		min-width: 0;
		margin-left: 12px;
	}

	.name-row {
		display: flex;
		align-items: center;
	}

	.nickname {
		font-size: 18px;
		font-weight: 700;
		color: #fff;
	}

	.vip-wrap {
		display: flex;
		margin-left: 6px;
	}

	.signature {
		display: block;
		margin-top: 5px;
		font-size: 12px;
		color: rgba(255, 255, 255, 0.75);
	}

	.stats-card {
		display: flex;
		margin-top: 12px;
		padding: 14px 0;
		border: 1px solid var(--app-border-color, #ebedf0);
		border-radius: 14px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.stat-item {
		display: flex;
		flex: 1;
		flex-direction: column;
		align-items: center;
	}

	.stat-item + .stat-item {
		border-left: 1px solid var(--app-border-color, #ebedf0);
	}

	.stat-value {
		font-size: 18px;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.stat-label {
		margin-top: 4px;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.menu-group {
		margin-top: 12px;
	}

	.color-row {
		display: flex;
		align-items: center;
	}

	.color-dot {
		width: 18px;
		height: 18px;
		margin-left: 8px;
		box-sizing: border-box;
		border: 2px solid transparent;
		border-radius: 50%;
	}

	.color-dot.is-active {
		border-color: var(--app-text-color, #1a1a1a);
	}
</style>
