<template>
	<view style="position: relative;">
		<image style="width: 100vw;height: 100vw;max-height: 350px;" :src="BASE_URL + item.photo" mode="aspectFill"></image>
		<view class="flex flex-col items-center justify-center" style="max-height: 50vw;" :style="fadeStyle">
			<text class="text-30px font-bold p-t-10px">{{ item.name }}</text>
			<text class="text-12px mt-8px" @click.stop="goUser"><text style="color: var(--app-sub-text-color);">by </text>{{ item.userId == 0 ? '官方用户' : item.user.nickname }}</text>

			<view class="flex justify-center m-t-10px m-b-15px">
				<!-- <view class="flex items-center justify-center">
					<icon size="100px" style="color: #fff;" name="play-start"></icon>
				</view> -->
				<nut-button @click="onPlayClick" style="width: 90px;position: relative;right: 10px;" shape="round">
				    <template #icon>
						<nut-icon size="25px" style="color: var(--app-text-color);" name="play-start"></nut-icon>
				    </template>
				</nut-button>

				<nut-button @click="autoCollect()" style="width: 90px;position: relative;left: 10px;" shape="round">
				    <template #default>
						<view style="position: relative;">
							<view class="flex">
								<nut-icon v-if="!item.isCollected" size="25px" style="color: var(--app-text-color);" name="heart2"></nut-icon>
								<nut-icon v-if="item.isCollected" size="25px" style="color: red;" name="heart-fill"></nut-icon>

							</view>
							<view v-if="item.collectCount > 0" class="rounded-3xl px-4px" style="position: absolute;right: -10px;top: -5px;background-color: red;line-height: 12px;">
								<text style="color: white;position: relative;top: -0.4px;" class="text-9px font-bold" >{{ item.collectCount > 99 ? '99+' : item.collectCount }}</text>
							</view>

						</view>
				    </template>
				</nut-button>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { computed, watch } from 'vue';
	import { BASE_URL } from '../api/api';
	import { useThemeStore } from '@/stores/theme';
	import { useAuthStore } from '../stores/auth';

	const props = defineProps({
		item: {
			type: Object,
			default: {}
		}
	})

	const emit = defineEmits(['playClick', 'collect', 'uncollect']);

	const themeStore = useThemeStore();

	const authStore = useAuthStore();

	function onPlayClick(){
		emit('playClick');
	}

	// 点击歌单作者进入用户主页
	function goUser(){
		if (props.item.userId && props.item.userId != 0) {
			uni.navigateTo({
				url: '/pages/user/userDetail?id=' + props.item.userId
			});
		}
	}

	function onCollect(){
		if(!authStore.token){
			uni.showToast({
				icon: 'none',
				title: '请先登录'
			});
			return;
		}
		emit('collect')
	}

	function onUncollect(){
		if(!authStore.token){
			uni.showToast({
				icon: 'none',
				title: '请先登录'
			});
			return;
		}
		emit('uncollect')
	}

	function hexToRgb(hex) {
		const value = String(hex || '').replace('#', '');
		const full = value.length === 3
			? value.split('').map(char => char + char).join('')
			: value;
		const num = parseInt(full, 16);
		if (Number.isNaN(num)) {
			return '255, 255, 255';
		}
		return `${(num >> 16) & 255}, ${(num >> 8) & 255}, ${num & 255}`;
	}

	function autoCollect(){
		if(!props.item.isCollected){
			onCollect()
		} else if(props.item.isCollected){
			onUncollect()
		}
	}

	// 渐变终点颜色跟随主题背景色：浅色为白色系，暗黑为深色
	const fadeRgb = computed(() => hexToRgb(themeStore.palette.background));

	const fadeStyle = computed(() => ({
		background: `linear-gradient(180deg, rgba(${fadeRgb.value}, 0) 0%, rgba(${fadeRgb.value}, 0.78) 50%, rgba(${fadeRgb.value}, 1) 100%)`,
		width: '100%',
		height: '30vw',
		position: 'absolute',
		left: 0,
		bottom: 0
	}));

	// watch(() => props.item.isCollected, (value) => {
	// 	console.log(value);
	// },{deep: true})
</script>

<style scoped>

</style>
