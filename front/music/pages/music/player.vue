<template>
	<view
		class="player-page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="pageStyle"
	>
		<view class="flex">
			<nut-icon @click="back()" style="position: absolute;left: 3px;top: env(safe-area-inset-top, 0px);padding: 14px;z-index: 100;" name="rect-left"></nut-icon>
			<nut-tabs swipeable class="w-full" v-model="value">
			    <nut-tab-pane style="--nut-tab-pane-background: var(--app-bg)" title="播放" pane-key="1">
					<MusicCoverVue :playing="playerStore.playing" :item="musicDetail"></MusicCoverVue>
					<MusicPlayerMusicInfoVue :item="musicDetail" class="m-t-10px"></MusicPlayerMusicInfoVue>
				</nut-tab-pane>
			    <nut-tab-pane style="--nut-tab-pane-background: var(--app-bg)" title="歌词" pane-key="2">
					<LrcPlayerVue @seek="playerStore.seek($event)" :currentTime="playerStore.currentTime" :lrc="musicDetail.lyrics" :height="lyricsHeight"></LrcPlayerVue>
				</nut-tab-pane>

			</nut-tabs>
		</view>


		<PlayerPageBarVue :item="musicDetail" class="player-bar" style="position: fixed;left: 0;width: calc(100% - 40px);bottom: 0;"></PlayerPageBarVue>
	</view>

</template>

<script setup>
	import { onHide, onLoad, onShow, onUnload } from '@dcloudio/uni-app';
	import { computed, nextTick, onMounted, ref } from 'vue';
	import { useThemeStore } from '@/stores/theme';
	import { usePlayerStore } from '@/stores/player';
	import { useAuthStore } from '@/stores/auth';
	import MusicCoverVue from '../../components/MusicCover.vue';
	import MusicPlayerMusicInfoVue from '../../components/MusicPlayerMusicInfo.vue';
	import PlayerPageBarVue from '../../components/PlayerPageBar.vue';
	import LrcPlayerVue from '../../components/LrcPlayer.vue';
	import { getSongDetail } from '@/api/music';

	const value = ref(1);

	const themeStore = useThemeStore()
	const playerStore = usePlayerStore()
	const authStore = useAuthStore()

	const playerBarHeight = ref(143)

	const pageStyle = computed(() => ({
		...themeStore.themeVars,
		'--player-bar-height': playerBarHeight.value + 'px'
	}))

	// 苹果 Safari 的 100vh 包含浏览器底部工具栏区域，会算高导致歌词被播放条遮挡
	const viewportUnit = (() => {
		if (typeof CSS !== 'undefined' && typeof CSS.supports === 'function'
			&& CSS.supports('height', '100dvh')) {
			return 'dvh'
		}
		return 'vh'
	})()

	// 歌词页：可视视口高度 - Tabs 标题栏 46px - 底部播放条 - 20px 留白
	const lyricsHeight = computed(() => {
		return `calc(100${viewportUnit} - env(safe-area-inset-top, 0px) - 46px - ${playerBarHeight.value}px - 20px - env(safe-area-inset-bottom, 0px))`
	})

	// 歌曲id
	const musicId = ref(0);

	// 当前歌曲信息由 Pinia 播放器统一维护
	const musicDetail = computed(() => playerStore.currentSong || {});

	function updateCurrentTime(event){
		// console.log('歌曲进度', event);
		playerStore.seek(event);
	}

	onMounted(() => {
		nextTick(() => {
			uni.createSelectorQuery()
				.select('.player-bar')
				.boundingClientRect((rect) => {
					if (rect && rect.height) {
						playerBarHeight.value = rect.height
					}
				})
				.exec()
		})
	})

	// 播放页保持屏幕常亮
	function setKeepScreenOn(keepScreenOn){
		uni.setKeepScreenOn({
			keepScreenOn
		})
	}

	onShow(() => {
		themeStore.applySystemTheme()
		setKeepScreenOn(true)
	})

	onHide(() => {
		setKeepScreenOn(false)
	})

	onUnload(() => {
		setKeepScreenOn(false)
	})

	onMounted(() => {
		if(!musicId.value){
			return;
		}
		// 携带 token 请求详情，保证返回当前用户的 isCollected 收藏状态
		getSongDetail(musicId.value, authStore.token).then(res => {
			playerStore.play(res);
		})
	})

	onLoad((e) => {
		if(e.musicId != null){
			musicId.value = e.musicId;
		}
	})

	function back(){
		// console.log(1000);
		uni.navigateBack()
	}
</script>

<style scoped>
	.player-page {
		min-height: 100vh;
		padding-top: env(safe-area-inset-top, 0px);
		box-sizing: border-box;
	}

	:deep(.nut-tabs) {
	  overflow: clip;
	}
	:deep(.nut-tabs__titles) {
	  position: sticky;
	  top: 0;
	  z-index: 10;
	  background: var(--app-card-bg, #fff);
	}
</style>
