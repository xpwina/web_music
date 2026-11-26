<template>
	<view style="padding: var(--nut-tab-pane-padding, 24px 20px); padding-bottom: calc(24px + env(safe-area-inset-bottom, 0px));">
		<view style="--nut-range-bar-btn-width: 10px;--nut-range-bar-btn-height: 10px;">
			<nut-range step="0.001" :hidden-range="true" :hidden-tag="true" v-model="val" @change="change"></nut-range>
		</view>
		<view class="flex justify-between my-15">
			<text class="text-10px">{{ updateCurrentTime() }}</text>
			<text class="text-10px">{{ updateDuration() }}</text>
		</view>

		<view class="flex items-center justify-between">
			<nut-animate type="ripple" action="click">
				<!-- 3 全部循环播放 -->
				<text @click="changePlayMode(2)" v-show="playStatus == 3" class="iconfont icon-yuanxunhuanbofang text-26px"></text>
				<!-- 2 随机播放 -->
				<text @click="changePlayMode(1)" v-show="playStatus == 2" class="iconfont icon-suijibofang text-26px"></text>
				<!-- 1 单曲循环 -->
				<text @click="changePlayMode(0)" v-show="playStatus == 1" class="iconfont icon-danquxunhuan text-26px"></text>
				<!-- 0 单曲播放 -->
				<text @click="changePlayMode(3)" v-show="playStatus == 0" class="iconfont icon-danqubofang text-26px"></text>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<text @click="playerStore.prev()" class="iconfont icon-zuobofang text-26px"></text>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<view style="background-color: var(--nut-primary-color);width: 50px;height: 50px;" class="flex items-center justify-center  rounded-full">
					<text @click="playerStore.play()" v-show="!playerStore.playing" style="position: relative;left: 2px;" class="iconfont icon-bofang text-26px text-white"></text>
					<text @click="playerStore.pause()" v-show="playerStore.playing" style="position: relative;left: 0.3px;" class="iconfont icon-tingzhi text-26px text-white"></text>

				</view>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<text @click="playerStore.next()" class="iconfont icon-youbofang text-26px"></text>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<text @click="showPopup = true" class="iconfont icon-biaoqian1 text-26px"></text>
			</nut-animate>

		</view>

		<MusicListPopupVue :showPopup="showPopup" @update:showPopup="showPopup = $event"></MusicListPopupVue>
	</view>

</template>

<script setup>
	import { ref, watch } from 'vue';
	import MusicListPopupVue from './MusicListPopup.vue';
	import { usePlayerStore } from '../stores/player';

	const playerStore = usePlayerStore();

	const val = ref(0);

	const isPlaying = ref(true);

	// 播放状态 0 播放1遍后停止 1 单曲循环 2 随机播放 3 全部循环
	const playStatus = ref(playerStore.playMode);

	const showPopup = ref(false);

	const props = defineProps({
		item: {
			type: Object,
			default: {}
		}
	})

	function change(val){
		// console.log(val);
		playerStore.seek(val / 100 * playerStore.duration)
	}

	function changePlayMode(mode){
		playStatus.value = mode;
		playerStore.setPlayMode(mode);
		showTip();
	}

	function showTip(){
		if(playStatus.value == 0){
			uni.showToast({
				icon: 'none',
				title: '单曲播放'
			})
		}
		if(playStatus.value == 1){
			uni.showToast({
				icon: 'none',
				title: '单曲循环'
			})
		}

		if(playStatus.value == 2){
			uni.showToast({
				icon: 'none',
				title: '随机播放'
			})
		}

		if(playStatus.value == 3){
			uni.showToast({
				icon: 'none',
				title: '全部循环'
			})
		}

	}

	function updateCurrentTime(){
		var second = parseInt(playerStore.currentTime % 60);
		var minute = parseInt(playerStore.currentTime / 60);

		if(second <= 9){
			second = '0' + second;
		}

		if(minute <= 9){
			minute = '0' + minute;
		}

		return minute + ':' + second;
	}

	function updateDuration(){
		var second = parseInt(playerStore.duration % 60);
		var minute = parseInt(playerStore.duration / 60);

		if(second <= 9){
			second = '0' + second;
		}

		if(minute <= 9){
			minute = '0' + minute;
		}

		return minute + ':' + second;
	}

	watch(() => playerStore.currentTime, (value) => {
		// console.log(value);
		val.value = value / playerStore.duration * 100;
	})

	watch(() => playerStore.playing, (value) => {
		isPlaying.value = !value;
	})

	watch(() => playerStore.playMode, (value) => {
		playStatus.value = value;
	})

	// watch(isPlaying, (value) => {
	// 	if(value == true){
	// 		playerStore.play();
	// 	} else {
	// 		playerStore.pause();
	// 	}

	// })
</script>

<style scoped>

</style>
