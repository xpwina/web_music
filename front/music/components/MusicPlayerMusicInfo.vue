<template>
	<view class="">
		<view class="flex justify-between items-center">
			<text class="text-18px font-bold">{{ item.name }}</text>

			<nut-animate class="m-t-5px" type="ripple" action="click">
				<!-- <nut-badge :value="playerStore.currentSong?.collectCount+1000">
					<nut-icon @click="uncollect" v-show="isLike" style="color: red;" size="16px" name="heart-fill1"></nut-icon>
					<nut-icon @click="collect" v-show="!isLike" size="16px" name="heart"></nut-icon>
				</nut-badge> -->
				<view class="" style="position: relative;">
					<view class="">
						<nut-icon @click="uncollect" v-show="playerStore.currentSong?.isCollected" style="color: red;" size="16px" name="heart-fill1"></nut-icon>
						<nut-icon @click="collect" v-show="!playerStore.currentSong?.isCollected" size="16px" name="heart"></nut-icon>
					</view>
					<view v-if="playerStore.currentSong?.collectCount > 0" class="rounded-3xl px-4px" style="position: absolute;right: -10px;top: -5px;background-color: red;line-height: 8px;">
						<text style="color: white;position: relative;top: -2px;" class="text-9px font-bold" >{{ (playerStore.currentSong?.collectCount) > 99 ? '99+' : (playerStore.currentSong?.collectCount) }}</text>
					</view>
				</view>

			</nut-animate>
		</view>

		<text style="color: var(--app-sub-text-color);" class="text-14px font-bold">{{ item.author }}</text>

		<LrcPlayerVue @seek="updateCurrentTime" :currentTime="playerStore.currentTime" :lrc="item.lyrics" :height="lrcHeight"></LrcPlayerVue>
		<!-- <text style="color: var(--app-sub-text-color);" class="text-14px">每当我 感到疼痛</text> -->
	</view>

</template>

<script setup>
	import { computed, ref } from 'vue';
	import LrcPlayerVue from './LrcPlayer.vue';
	import { usePlayerStore } from '@/stores/player.js';

	const props = defineProps({
		item: {
			type: Object,
			default: {}
		}
	})

	const playerStore = usePlayerStore();

	// 收藏状态取自当前歌曲的 isCollected，异步查询在切歌时同步
	const isLike = computed(() => !!(playerStore.currentSong && playerStore.currentSong.isCollected))


	// 苹果 Safari 的 100vh 包含浏览器底部工具栏区域，优先使用动态视口单位 dvh
	const viewportUnit = (() => {
		if (typeof CSS !== 'undefined' && typeof CSS.supports === 'function'
			&& CSS.supports('height', '100dvh')) {
			return 'dvh'
		}
		return 'vh'
	})()

	// 视口高度减去：Tabs 标题栏、封面、标题行和底部播放条
	const lrcHeight = `calc(100${viewportUnit} - 62vw - 110px - 18px - var(--player-bar-height, 143px) - 20px)`

	function updateCurrentTime(event){
		// console.log('歌曲进度', event);
		playerStore.seek(event);
	}

	function collect(){
		playerStore.collectSong().catch(err => {
			uni.showToast({ title: err.message || '收藏失败', icon: 'none' });
		});
	}

	function uncollect(){
		playerStore.uncollectSong().catch(err => {
			uni.showToast({ title: err.message || '取消收藏失败', icon: 'none' });
		});
	}
</script>

<style>

</style>
