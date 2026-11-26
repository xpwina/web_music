<template>
	<view @click="playMusic" class="flex items-center py-10px m-r-15px">
		<image :src="BASE_URL + item.photo" style="width: 40px;height: 40px;" class="rounded-lg" mode="aspectFill"></image>
		<view class="flex flex-col h-full m-l-8px flex-1">
			<text class="text-12px">{{ item.name }}</text>
			<view class="flex items-center ">
				<nut-icon :customColor="rightColor" size="10" name="service"></nut-icon>
				<text :style="{color: rightColor}" style="font-size: 10px;"> {{ item.playCount }}</text>
			</view>
		</view>
		<nut-icon v-if="showRight" class="m-r-5" size="20" name="play-start"></nut-icon>
	</view>
</template>

<script setup>
	import { BASE_URL } from '../api/api';
	const props = defineProps({
		rightColor: {
			type: String,
			default: 'gray'
		},
		item: {
			type: Object,
			default: {}
		},
		showRight: {
			type: Boolean,
			default: true
		},
		clickable: {
			type: Boolean,
			default: true
		}
	})

	function playMusic(){
		if (!props.clickable) {
			return
		}
		uni.navigateTo({
			url: '/pages/music/player?musicId=' + props.item.id
		})
	}
</script>

<style scoped>

</style>
