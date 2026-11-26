<template>
	<view class="index-banner">
		<nut-swiper
			:init-page="0"
			:auto-play="3000"
			pagination-visible
			pagination-color="#426543"
			pagination-unselected-color="#808080"
			style="height: 48vw;"
		>
			<nut-swiper-item
				v-for="(item, index) in banners"
				:key="index"
				class="banner-item"
			>
				<image
					class="banner-image"
					:src="BASE_URL + item.image"
					mode="scaleToFill"
					@click="touchImage(item.link)"
				/>
			</nut-swiper-item>
		</nut-swiper>
	</view>
</template>

<script setup>
	import { request } from '@/utils/request'
	import { BASE_URL, api } from '@/api/api'
	import { onMounted, ref } from 'vue';

	const emit = defineEmits(['click'])

	defineProps({
		list: {
			type: Array,
			default: () => [
				'https://storage.360buyimg.com/jdc-article/NutUItaro34.jpg',
				'https://storage.360buyimg.com/jdc-article/NutUItaro2.jpg',
				'https://storage.360buyimg.com/jdc-article/welcomenutui.jpg',
				'https://storage.360buyimg.com/jdc-article/fristfabu.jpg'
			]
		}
	})

	const banners = ref([]);

	function touchImage(link) {
		emit('click', link);
	}

	function requestBanners() {
		request({
			url: api.bannerListUrl,
			method: 'GET'
		}).then(res => {
			// console.log(res);
			banners.value = res;
		})
	}

	onMounted(() => {
		requestBanners()
	});
</script>

<style scoped>
	.index-banner {
		width: 100%;
	}

	.banner-item {
		height: 100%;
	}

	.banner-image {
		display: block;
		width: 100%;
		height: 100%;
	}
</style>
