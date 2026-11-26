<template>
	<view @click="jumpPlayer">
		<view class="flex py-10px">
			<image class="rounded-lg" style="width: 70px;height: 70px;" :src="BASE_URL + item.photo" mode="aspectFill"></image>
			<view class="flex items-center justify-between flex-1">
				<view class="flex flex-col justify-between h-full mx-10px">
					<text class="text-15px font-bold mt-4px">{{ item.name }}</text>
					<text :style="{color: rightColor}" class="text-13px">{{ item.typeName }}</text>
					<view class="flex items-center mb-4px">
						<nut-icon :customColor="rightColor" size="13" name="service"></nut-icon>
						<text :style="{color: rightColor}" style="font-size: 13px;"> {{ item.playCount }}</text>
					</view>
				</view>
				<nut-icon class="m-r-5" size="26" name="play-start"></nut-icon>
			</view>
		</view>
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
			default: null
		}
	})

	function jumpPlayer(){
		uni.navigateTo({
			url: '/pages/music/player?musicId=' + props.item.id
		})
	}
</script>

<style>

</style>
