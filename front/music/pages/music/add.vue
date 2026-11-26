<template>
	<view :class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top @on-click-right="back()" @on-click-back="autoCheck" :title="`已选定${checkedIds.length}首`" :left-text="leftText" desc="完成">
		    <!-- <template #left>
		      <div>Back</div>
		    </template> -->
		</nut-navbar>

		<nut-checkbox-group v-model="checkedIds">
			<nut-checkbox v-for="item in playerStore.playlist" style="width: calc(100% - 40px);padding: 0px 10px;" :label="item.id">
				<view class="">
					<SmallMusicItemVue  :showRight="false" :clickable="false" :item="item" ></SmallMusicItemVue>
				</view>
			</nut-checkbox>

		</nut-checkbox-group>

		<view style="width: 100vw;height: calc(108px + env(safe-area-inset-bottom, 0px));">

		</view>

		<view @click="showAddToPopup = true" style="position: fixed;left: 0;width: 100%;bottom: 0;background-color: var(--app-bg);padding-bottom: calc(30px + env(safe-area-inset-bottom, 0px));" class="flex justify-center items-center flex-col py-30px">
			<nut-icon style="width: 30px;height: 30px;" size="30px" name="checked"></nut-icon>
			<text class="text-14px">添加到</text>
		</view>

		<AddToVue :photo="firstPhoto" @update:showPopup="showAddToPopup = $event" :chooseMusicIds="checkedIds" :showPopup="showAddToPopup"></AddToVue>
	</view>

</template>

<script setup>
	import { onShow } from '@dcloudio/uni-app';
	import { ref, watch } from 'vue';
	import SmallMusicItemVue from '../../components/SmallMusicItem.vue';
	import { usePlayerStore } from '../../stores/player';
	import { useThemeStore } from '@/stores/theme';
	import AddToVue from '../../components/AddTo.vue';

	const themeStore = useThemeStore();

	// 已选中的歌曲 id
	const checkedIds = ref([]);

	const leftText = ref('全选');

	const showAddToPopup = ref(false);

	const firstPhoto = ref('');

	onShow(() => {
		themeStore.applySystemTheme()
	})

	const playerStore = usePlayerStore();

	function log(txt){
		console.log(txt);
	}

	function back(){
		if (getCurrentPages().length > 1) {
			uni.navigateBack();
			return;
		}
		// 没有上一页时回到首页
		uni.reLaunch({
			url: '/pages/index/index'
		});
	}

	function autoCheck(){
		if(checkedIds.value.length == playerStore.playlist.length){

			checkedIds.value = [];
		} else {

			checkedIds.value = [];
			for(var i = 0; i < playerStore.playlist.length; i++){
				checkedIds.value.push(playerStore.playlist[i].id);
			}
		}
	}

	watch(checkedIds, (value) => {
		if(value.length == playerStore.playlist.length){
			leftText.value = "全不选";
		} else {
			leftText.value = "全选";
		}
		const first = value.length
			? playerStore.playlist.find(item => item.id === value[0])
			: null;
		firstPhoto.value = first && first.photo ? first.photo : '';
	}, { deep: true })
</script>

<style>
</style>
