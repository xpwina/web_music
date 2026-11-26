<template>
	<nut-navbar fixed safe-area-inset-top :title="title" :left-show="true"></nut-navbar>
	<!-- <MusicPageVue></MusicPageVue> -->
	<!-- <MusicItemVue class="px-20" :item="item" v-for="item in musicList"></MusicItemVue> -->
	<MusicGroupListItemVue class="px-20" :item="item" v-for="item in musicGroupList"></MusicGroupListItemVue>

	<nut-empty v-if="musicGroupList.length == 0" description="没有歌单数据"></nut-empty>

	<view style="height: calc(20px + env(safe-area-inset-bottom, 0px));"></view>
</template>

<script setup>
	import { onLoad, onReachBottom } from '@dcloudio/uni-app';
	import MusicGroupListItemVue from '../../components/MusicGroupListItem.vue';
	import { onMounted, ref } from 'vue';
	import { getHotSongListsPage, getPreferSongListsPage, getMyCollectedSongLists, getMySongLists } from '../../api/music';
	import { useAuthStore } from '../../stores/auth';


	const title = ref('');
	const type = ref('');
	const page = ref(1);

	const musicGroupList = ref([]);

	const authStore = useAuthStore();

	onMounted(() => {
		musicGroupList.value = [];
		page.value = 1;

		if(type.value == 'self_music_group'){
			// 用户个人歌单
			getMySongLists({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}



		if(type.value == 'collect_music_group'){
			// 收藏歌单
			getMyCollectedSongLists({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'hot_music_group'){
			// 热门歌单
			getHotSongListsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'prefer_music_group'){
			// 推荐歌单
			getPreferSongListsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}

	})

	onReachBottom(() => {
		page.value++;
		if(type.value == 'self_music_group'){
			// 用户个人歌单
			getMySongLists({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'collect_music_group'){
			// 收藏歌单
			getMyCollectedSongLists({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}
		if(type.value == 'prefer_music_group'){
			// 推荐歌单
			getPreferSongListsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}
		if(type.value == 'hot_music_group'){
			// 热门歌单
			getHotSongListsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			})
		}
	});

	onLoad((e) => {
		title.value = e.title;
		type.value = e.type;
	})
</script>

<style scoped>
</style>
