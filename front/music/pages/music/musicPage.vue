<template>
	<nut-navbar fixed safe-area-inset-top :desc="editMusicGroup" :title="title" :left-show="true" @click-right="openEdit"></nut-navbar>

	<MusicGroupImageVue @collect="onCollect" @uncollect="onUncollect" @playClick="setPlayList();playFirst();" v-if="detail" :item="detail"></MusicGroupImageVue>

	<!-- <MusicPageVue></MusicPageVue> -->
	<MusicItemVue @click="setPlayList" class="px-20" :item="item" v-for="item in musicList"></MusicItemVue>

	<nut-empty v-if="musicList.length == 0" description="没有歌曲数据"></nut-empty>

	<view style="height: calc(20px + env(safe-area-inset-bottom, 0px));"></view>
</template>

<script setup>
	import { onLoad, onReachBottom } from '@dcloudio/uni-app';
	import MusicGroupImageVue from '../../components/MusicGroupImage.vue';
	import MusicItemVue from '../../components/MusicItem.vue';
	import { computed, onMounted, ref } from 'vue';
	import { getMostCollectedSongsPage, getMostPlayedSongsPage, getMyCollectedSongsPage, getNewSongsPage, getSongListSongs, collectMySongList, uncollectMySongList, getMyRecentSongsPage } from '../../api/music';
	import { useAuthStore } from '../../stores/auth';
	import { usePlayerStore } from '../../stores/player';

	const title = ref('');
	const type = ref('');
	const musicGroupId = ref(0);
	const page = ref(1);
	const musicList = ref([]);

	const detail = ref(null)

	const authStore = useAuthStore();
	const playerStore = usePlayerStore();

	const editMusicGroup = computed(() => {
		if(detail.value != null && type.value == 'from_music_group' && authStore.userId == detail.value.userId && authStore.userId != 0){
			return '编辑歌单';
		}

		if(authStore.token){
			return '添加到';
		}

		return '';
	})

	function setPlayList(){
		playerStore.setPlaylist(musicList.value);
	}

	function jumpAdd(){
		uni.navigateTo({
			url: '/pages/music/add'
		})
	}

	// 歌单属于当前用户时，右上角进入编辑页
	function openEdit(){
		if(editMusicGroup.value == '添加到'){
			// console.log('添加到');
			setPlayList();
			jumpAdd();
			return;
		}
		if (!editMusicGroup.value) {
			return;
		}
		uni.navigateTo({
			url: '/pages/music/editSongList?id=' + musicGroupId.value
		});
	}

	function playFirst(){
		if(musicList.value.length > 0){
			// playerStore.play(musicList.value[0]);
			uni.navigateTo({
				url: '/pages/music/player?musicId=' + musicList.value[0].id
			})
		}

	}

	function onCollect(){
		collectMySongList(musicGroupId.value, authStore.token).then(res => {
			detail.value.isCollected = !detail.value.isCollected;
			detail.value.collectCount++;
		})
	}

	function onUncollect(){
		uncollectMySongList(musicGroupId.value, authStore.token).then(res => {
			detail.value.isCollected = !detail.value.isCollected;
			detail.value.collectCount--;
		})
	}

	onMounted(() => {
		musicList.value = [];
		page.value = 1;
		if(type.value == 'recent_play'){
			// 来自用户最近播放
			getMyRecentSongsPage({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
				// detail.value = res.songList;
			})
		}

		if(type.value == 'from_music_group'){
			// 来自歌单获取
			getSongListSongs(musicGroupId.value, {
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
				detail.value = res.songList;
			})
		}
		if(type.value == 'new_song'){
			// 最新音乐
			getNewSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'my_song'){
			// 我的收藏
			getMyCollectedSongsPage({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'most_play'){
			// 最多播放
			getMostPlayedSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'most_collect'){
			// 最多收藏
			getMostCollectedSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}
	})

	onLoad((e) => {
		title.value = e.title;
		type.value = e.type;
		if(e.musicGroupId != null){
			musicGroupId.value = e.musicGroupId;
		}
	})

	onReachBottom(() => {
		page.value++;
		if(type.value == 'recent_play'){
			// 来自用户最近播放
			getMyRecentSongsPage({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
				// detail.value = res.songList;
			})
		}
		if(type.value == 'from_music_group'){
			// 来自歌单获取
			getSongListSongs(musicGroupId.value, {
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}

			})
		}
		if(type.value == 'new_song'){
			// 最新音乐
			getNewSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'my_song'){
			// 我的收藏
			getMyCollectedSongsPage({
				page: page.value,
				size: 20
			}, authStore.token).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'most_play'){
			// 最多播放
			getMostPlayedSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}

		if(type.value == 'most_collect'){
			// 最多收藏
			getMostCollectedSongsPage({
				page: page.value,
				size: 20
			}).then(res => {
				console.log(title.value, res.records);
				for(var i = 0; i < res.records.length; i++){
					musicList.value.push(res.records[i]);
				}
			})
		}
	})
</script>

<style scoped>
</style>
