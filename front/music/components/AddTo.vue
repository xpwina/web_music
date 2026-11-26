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
			<view class="h-400px">
				<view class="p-t-20px p-b-10px px-15px">
					<view class="flex justify-between">
						<text class="text-15px">已选定{{ chooseMusicIds.length }}首添加到</text>
						<text @click="handleVisibleChange(false)" class="text-15px">取消</text>
					</view>
				</view>
				<scroll-view @scrolltolower="loadMoreMusicGroup" class="h-340px " scroll-y="true" >
					<view >
						<view class="px-15px">
							<view @click="editVisible = true" class="flex items-center p-t-10px">
								<view style="background-color: var(--app-bg);width: 70px;height: 70px;" class="flex justify-center items-center rounded-lg">
									<nut-icon size="35px" name="plus"></nut-icon>

								</view>
								<text class="text-14px ml-10px">新建歌单</text>
							</view>

							<view @click="addMusicToCollect()" class="flex items-center p-t-10px">
								<view style="background-color: lightpink;width: 70px;height: 70px;" class="flex justify-center items-center rounded-lg">
									<nut-icon style="color: white;" size="30px" name="heart-fill"></nut-icon>

								</view>

								<view class="flex flex-col ml-10px">
									<text class="text-14px m-b-2px">我的收藏</text>
									<text class="text-13px m-t-2px">{{ collectCount }}首</text>
								</view>

							</view>

							<view @click="appendMusicToGroup(item.id)" v-for="item in musicGroupList" class="flex items-center p-t-10px">
								<view style="width: 70px;height: 70px;" class="flex justify-center items-center rounded-lg">
									<image style="width: 100%;height: 100%;" :src="BASE_URL + item.photo" mode="aspectFill"></image>
								</view>

								<view class="flex flex-col ml-10px">
									<text class="text-14px m-b-2px">{{ item.name }}</text>
									<text class="text-13px m-t-2px">{{ item.songCount }}首</text>
								</view>
							</view>

						</view>
					</view>

				</scroll-view>

			</view>
		</nut-popup>

		<EditDialog
			v-model="editVisible"
			title="新建歌单"
			placeholder="请输入歌单名称"
			:maxlength="20"
			@confirm="setMusicGroupName"
		></EditDialog>
	</view>
</template>

<script setup>
	import { onMounted, ref, watch } from 'vue';
	import EditDialog from '@/components/EditDialog.vue';
	import { createMySongList, getMyCollectedSongsCount, batchCollectMySongs, getMySongLists, addSongsToMySongList } from '@/api/music';
	import { useAuthStore } from '../stores/auth';
	import { BASE_URL } from '../api/api';

	const editVisible = ref(false);
	const authStore = useAuthStore();

	const collectCount = ref(0);

	const props = defineProps({
		showPopup: {
			type: Boolean,
			default: false
		},
		chooseMusicIds: {
			type: Array,
			default: []
		},
		photo: {
			type: String,
			default: ''
		}
	})

	const emit = defineEmits(['update:showPopup']);

	const pageNum = ref(1);
	const musicGroupList = ref([]);
	const pageEnded = ref(false);

	function loadMoreMusicGroup(){
		pageNum.value++;
		// musicGroupList.value = [];

		getMySongLists({page: pageNum.value, size: 10}, authStore.token).then(res => {
			if(res.records.length == 0){
				pageEnded.value = true;
			}
			if(pageEnded.value == false){
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			}

		})
	}

	function handleVisibleChange(visible) {
		emit('update:showPopup', visible)
	}

	function setMusicGroupName(value){
		// console.log(value);
		editVisible.value = false;
		handleVisibleChange(false);
		createMySongList({
			name: value,
			songIds: props.chooseMusicIds,
			photo: props.photo
		}, authStore.token).then(res => {
			uni.showToast({
				icon: 'none',
				title: '歌单创建成功'
			});
			setTimeout(() => {
				uni.navigateTo({
					url: `/pages/music/musicPage?type=from_music_group&musicGroupId=${res.id}&title=${res.name}`
				})
			}, 500);
		})
	}

	function addMusicToCollect(){
		batchCollectMySongs(props.chooseMusicIds, authStore.token).then(res => {
			// editVisible.value = false;
			handleVisibleChange(false);
			uni.showToast({
				icon: 'none',
				title: '已添加到我的收藏'
			})
		});
	}

	function loadMusicGroupFirst(){
		pageNum.value = 1;
		musicGroupList.value = [];

		getMySongLists({page: pageNum.value, size: 10}, authStore.token).then(res => {
			if(res.records.length == 0){
				pageEnded.value = true;
			}
			if(pageEnded.value == false){
				for(var i = 0; i < res.records.length; i++){
					musicGroupList.value.push(res.records[i]);
				}
			}

		});
	}

	function appendMusicToGroup(id){
		addSongsToMySongList(id, props.chooseMusicIds, authStore.token).then(res => {
			handleVisibleChange(false);
			uni.showToast({
				icon: 'none',
				title: '已添加到歌单'
			})
		});
	}

	onMounted(() => {
		getMyCollectedSongsCount(authStore.token).then(res => {
			collectCount.value = res;
		});
		loadMusicGroupFirst();
	})

	watch(() => props.showPopup, (value) => {
		// console.log(value);
		if(value == true){
			loadMusicGroupFirst();
		}
	})
</script>

<style>

</style>
