<template>
	<view v-if="musicGroupList.length > 0">
		<view class="flex justify-between mt-10px items-center">
			<text class="text-18px font-bold">{{ title }}</text>
			<nut-icon @click="jumpByType()" :customColor="rightColor" size="16" name="rect-right" />
		</view>

		<view class="">
			<nut-swiper
				:loop="false"
			    :pagination-visible="musicGroupList.length > 3"
			    pagination-color="#426543"
			    pagination-unselected-color="#808080"
			>
				<nut-swiper-item v-for="(item, index) in getMusicGroupCount()" :style="`height: calc(90px * ${ Math.min(3, musicGroupList.length) });`">
					<MusicGroupListItemVue :item="item2" v-for="item2 in getMusicGroupList(index)" :rightColor="rightColor"></MusicGroupListItemVue>
				</nut-swiper-item>
			</nut-swiper>

		</view>
	</view>
</template>

<script setup>
	import { useThemeStore, PRIMARY_COLORS } from '@/stores/theme'
	import MusicGroupListItemVue from './MusicGroupListItem.vue';
	import { onMounted, ref } from 'vue';
	import { request } from '../utils/request';
	import { api } from '../api/api';
	import { getHotSongLists, getPreferSongLists } from '../api/music';

	const props = defineProps({
		rightColor: {
			type: String,
			default: 'gray'
		},
		title: {
			type: String,
			default: '歌单列表'
		},
		type: {
			type: String,
			default: ''
		}
	});

	const musicGroupList = ref([]);

	function jumpByType(){
		// console.log(props.type);
		uni.navigateTo({
			url: '/pages/music/musicGroupPage?title=' + props.title + '&type=' + props.type
		})
	}

	function getMusicGroupList(index, count = 3){
		var array = [];
		for(var i = 0; i < musicGroupList.value.length; i++){
			if(i >= index * 3 && i < (index + 1) * 3){
				array.push(musicGroupList.value[i]);
			}
		}
		return array;
	}

	function getMusicGroupCount(count = 3){
		if(musicGroupList.value.length % count == 0){
			return parseInt(musicGroupList.value.length / 3);
		} else {
			return parseInt(musicGroupList.value.length / 3) + 1;
		}

	}

	onMounted(() => {
		if(props.type == 'hot_music_group'){
			getHotSongLists().then(res => {
				// console.log('hot_music_group', res);
				musicGroupList.value = res;
			})
		}
		if(props.type == 'prefer_music_group'){
			getPreferSongLists().then(res => {
				// console.log('hot_music_group', res);
				musicGroupList.value = res;
			})
		}
	});



</script>

<style scoped>

</style>
