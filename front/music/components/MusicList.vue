<template>
	<view @click="setPlayList" v-if="musicList.length > 0">
		<view class="flex justify-between mt-10px items-center">
			<text class="text-18px font-bold">{{ title }}</text>
			<nut-icon @click.stop="jumpByType()" :customColor="rightColor" size="16" name="rect-right" />
		</view>

		<view class="">
			<nut-swiper
				:loop="false"
			    :pagination-visible="musicList.length > 3"
			    pagination-color="#426543"
			    pagination-unselected-color="#808080"
			>
				<nut-swiper-item v-for="(item, index) in getMusicCount()" :style="`height: calc(90px * ${ Math.min(3, musicList.length) });`">
					<MusicItemVue :item="item2" v-for="item2 in getMusicList(index)" :rightColor="rightColor"></MusicItemVue>
				</nut-swiper-item>
			</nut-swiper>

		</view>
	</view>
</template>

<script setup>
	import { useThemeStore, PRIMARY_COLORS } from '@/stores/theme'
	import MusicItemVue from './MusicItem.vue';
	import { onMounted, ref } from 'vue';
	import { getNewSongs, getMostPlayedSongs, getMostCollectedSongs, getHotSongLists, getMyCollectedSongs} from '@/api/music'
	import { request } from '../utils/request';
	import { api } from '../api/api';
	import { useAuthStore } from '../stores/auth';
	import { usePlayerStore } from '../stores/player';

	const authStore = useAuthStore();

	const playerStore = usePlayerStore();

	const props = defineProps({
		rightColor: {
			type: String,
			default: 'gray'
		},
		title: {
			type: String,
			default: '您的好歌'
		},
		type: {
			type: String,
			default: ''
		}
	})

	const musicList = ref([]);

	function jumpByType(){
		// console.log(props.type);
		uni.navigateTo({
			url: '/pages/music/musicPage?title=' + props.title + '&type=' + props.type
		})
	}

	function getMusicList(index, count = 3){
		var array = [];
		for(var i = 0; i < musicList.value.length; i++){
			if(i >= index * 3 && i < (index + 1) * 3){
				array.push(musicList.value[i]);
			}
		}
		return array;
	}

	function getMusicCount(count = 3){
		if(musicList.value.length % count == 0){
			return parseInt(musicList.value.length / 3);
		} else {
			return parseInt(musicList.value.length / 3) + 1;
		}

	}

	function setPlayList(){
		playerStore.setPlaylist(musicList.value);
	}

	onMounted(() => {
		if(props.type == 'my_song'){
			getMyCollectedSongs({ current: 1, size: 20 }, authStore.token).then(res => {
				// console.log('my_song', res);
				musicList.value = res.records;
				// playerStore.setPlaylist(musicList.value);
			})
		}
		if(props.type == 'new_song'){
			getNewSongs().then(res => {
				// console.log('new_song', res);
				musicList.value = res;
				// playerStore.setPlaylist(musicList.value);
			})
		}
		if(props.type == 'most_play'){
			getMostPlayedSongs().then(res => {
				// console.log('most_play', res);
				musicList.value = res;
				// playerStore.setPlaylist(musicList.value);
			})
		}
		if(props.type == 'most_collect'){
			getMostCollectedSongs().then(res => {
				// console.log('most_collect', res);
				musicList.value = res;
				// playerStore.setPlaylist(musicList.value);
			})
		}


	});
</script>

<style scoped>

</style>
