<template>
	<view>
		<nut-popup
			:visible="showPopup"
			position="bottom"
			round
			safe-area-inset-bottom
			@update:visible="handleVisibleChange"
			style="background-color: var(--app-card-bg);"
		>
			<view class="h-400px px-15px">
				<view class="py-20px">
					<view class="flex items-center justify-between">
						<nut-animate type="ripple" action="click">
							<view class="flex items-center m-b-10px">
								<!-- 3 全部循环播放 -->
								<text @click="changePlayMode(2)" v-show="playStatus == 3" class="iconfont icon-yuanxunhuanbofang text-18px" style="color: var(--app-sub-text-color)"></text>
								<!-- 2 随机播放 -->
								<text @click="changePlayMode(1)" v-show="playStatus == 2" class="iconfont icon-suijibofang text-18px" style="color: var(--app-sub-text-color)"></text>
								<!-- 1 单曲循环 -->
								<text @click="changePlayMode(0)" v-show="playStatus == 1" class="iconfont icon-danquxunhuan text-18px" style="color: var(--app-sub-text-color)"></text>
								<!-- 0 单曲播放 -->
								<text @click="changePlayMode(3)" v-show="playStatus == 0" class="iconfont icon-danqubofang text-18px" style="color: var(--app-sub-text-color)"></text>

								<text @click="changePlayModeAuto()" class="text-16px m-l-10px m-b-2px" style="color: var(--app-sub-text-color)">{{ getListPlayType() }}</text>
							</view>

						</nut-animate>

						<nut-icon v-if="authStore.token" @click="jumpAdd" size="22px" class="m-b-14px" style="color: var(--app-sub-text-color);" name="plus"></nut-icon>
					</view>
					<MusicListPopupItemVue @onPlay="playerStore.play($event);handleVisibleChange(false)" @onDelete="playerStore.removeFromPlaylist($event.id)" :item="item" v-for="item in playerStore.playlist" :isPlaying="item.id == playerStore.currentSong.id"></MusicListPopupItemVue>
					<!-- <MusicListPopupItemVue :isPlaying="false"></MusicListPopupItemVue> -->
					<view class="" style="width: calc(100vw - 40px);height: 50px;">

					</view>
				</view>
			</view>

		</nut-popup>
	</view>
</template>

<script setup>
	import MusicListPopupItemVue from './MusicListPopupItem.vue';
	import { usePlayerStore } from '../stores/player';
	import { computed } from 'vue';
	import { useAuthStore } from '../stores/auth';

	const playerStore = usePlayerStore();

	const authStore = useAuthStore();

	// 播放状态 0 播放1遍后停止 1 单曲循环 2 随机播放 3 全部循环
	const playStatus = computed(() => playerStore.playMode);

	// 模式切换顺序：3 全部循环 → 2 随机 → 1 单曲循环 → 0 单曲播放 → 3
	const nextPlayMode = {
		3: 2,
		2: 1,
		1: 0,
		0: 3
	};

	defineProps({
		showPopup: {
			type: Boolean,
			default: false
		}
	})

	const emit = defineEmits(['update:showPopup'])

	function handleVisibleChange(visible) {
		emit('update:showPopup', visible)
	}

	function changePlayMode(mode){
		playerStore.setPlayMode(mode);
	}

	function changePlayModeAuto(){
		const mode = nextPlayMode[playStatus.value];
		changePlayMode(mode == null ? 3 : mode);
	}

	function getListPlayType(){
		if(playStatus.value == 0){
			return '只播此歌'
		}
		if(playStatus.value == 1){
			return '单曲循环'
		}
		if(playStatus.value == 2){
			return '随机播放'
		}
		if(playStatus.value == 3){
			return '全部循环'
		}

	}

	function jumpAdd(){
		uni.navigateTo({
			url: '/pages/music/add'
		})
	}
</script>

<style scoped>
</style>
