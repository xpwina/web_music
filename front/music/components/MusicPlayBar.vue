<template>
	<view v-if="playerStore.currentSong != null" class="">
		<view @click="jumpPlayer" class="px-10px flex items-center py-4px" style="background: var(--app-bg);">
			<image style="width: 45px;height: 45px;" :src="BASE_URL + playerStore.currentSong.photo" mode="aspectFill"></image>
			<view class="px-5px flex-1 flex flex-col">
				<text class="text-13px">{{ playerStore.currentSong.name }}</text>
				<text class="text-11px m-t-3px">{{ currentLyric }}</text>

			</view>


			<nut-animate type="ripple" action="click">
				<nut-icon @click.stop="uncollect" v-show="isLike" style="color: red;" class="m-r-16px" size="22px" name="heart-fill1"></nut-icon>
				<nut-icon @click.stop="collect" v-show="!isLike" class="m-r-16px" size="22px" name="heart"></nut-icon>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<nut-icon @click.stop="playerStore.pause()" v-show="playerStore.playing" style="color: var(--nut-primary-color);" size="30px" name="play-stop"></nut-icon>
				<nut-icon @click.stop="playerStore.play()" v-show="!playerStore.playing" style="color: var(--nut-primary-color);" size="30px" name="play-circle-fill"></nut-icon>
			</nut-animate>

			<nut-animate type="ripple" action="click">
				<nut-icon @click.stop="showPopup = true" size="24px" name="date" class="m-l-16px"></nut-icon>
			</nut-animate>


		</view>
		<nut-progress size="small" style="width:100vw;" :percentage="currentTime" :show-text="false" />

		<MusicListPopupVue :showPopup="showPopup" @update:showPopup="showPopup = $event"></MusicListPopupVue>
	</view>

</template>

<script setup>
	import { computed, ref, watch } from 'vue';
	import MusicListPopupVue from './MusicListPopup.vue';
	import { BASE_URL } from '../api/api';
	import { usePlayerStore } from '../stores/player';

	const playerStore = usePlayerStore();

	const showPopup = ref(false);

	// const isLike = ref(false);

	const isPlay = ref(false);

	const currentTime = ref(0);

	function jumpPlayer(){
		uni.navigateTo({
			url: '/pages/music/player'
		})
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

	watch(() => playerStore.currentTime, (value) => {
		currentTime.value = playerStore.duration ? value / playerStore.duration * 100 : 0;
	})

	// 在组件中响应式显示当前歌词
	const currentLyric = computed(() => playerStore.getCurrentLyric())

	// 收藏状态取自当前歌曲的 isCollected，异步查询在切歌时同步
	const isLike = computed(() => !!(playerStore.currentSong && playerStore.currentSong.isCollected))

	watch(() => playerStore.currentSong && playerStore.currentSong.id, (id) => {
		if (!id) {
			return;
		}
		playerStore.getSongCollectStatus().catch(() => {});
	}, { immediate: true })

	// watch(() => playerStore.currentSong, (value) => {
	// 	console.log('当前歌曲', value);
	// 	isLike.value = value.isCollected;
	// }, {deep: true})
</script>

<style scoped>

</style>
