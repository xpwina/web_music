<template>
	<view
		style="--nut-tab-pane-padding: 0px;"
	>
		<nut-category :category="categories" @change="handleChange">
			<view class="pane-wrap">
				<nut-category-pane #default>
					<SmallMusicItemVue @click="setPlayList" :item="item" v-for="item in allMusic" ></SmallMusicItemVue>
				</nut-category-pane>
			</view>
		</nut-category>
	</view>
</template>

<script setup>
	import { computed, onMounted, ref, watch } from 'vue'
	import { onReachBottom } from '@dcloudio/uni-app'

	import MusicItemVue from '../../components/MusicItem.vue'
	import SmallMusicItemVue from '../../components/SmallMusicItem.vue'

	import { getSongTypes, getSongsByType } from '@/api/music.js';
	import { usePlayerStore } from '../../stores/player';

	const playerStore = usePlayerStore();

	const props = defineProps({
		active: {
			type: Boolean,
			default: true
		}
	})

	const categories = ref([
		// { catName: '流行' }
	])

	const pageNum = ref(1);
	const pages = ref(0);
	const nowId = ref(0);
	const allMusic = ref([]);
	const loading = ref(false);
	const typesLoaded = ref(false);

	let requestSeq = 0;

	function loadPage(targetPage, force = false){
		if (!force && loading.value) {
			return;
		}
		const seq = ++requestSeq;
		loading.value = true;
		// alert('alert')
		getSongsByType(nowId.value, {page: targetPage, size: 40}).then(res => {
			if (seq !== requestSeq) {
				return;
			}
			const records = (res && res.records) || [];
			allMusic.value = targetPage === 1 ? records : allMusic.value.concat(records);
			pageNum.value = targetPage;
			pages.value = (res && res.pages) || 0;

			// playerStore.setPlaylist(allMusic.value);
		}).catch(() => {
		}).finally(() => {
			if (seq === requestSeq) {
				loading.value = false;
			}
		});
	}

	function handleChange(index) {
		nowId.value = categories.value[index].id;
		pageNum.value = 1;
		pages.value = 0;
		allMusic.value = [];
		loadPage(1, true);
	}

	function handleSelect(item) {
		uni.showToast({
			title: `选择：${item.catName}`,
			icon: 'none'
		})
	}

	function getAllTypes(){
		if (typesLoaded.value) {
			return;
		}
		typesLoaded.value = true;
		getSongTypes().then(res => {
			const types = res || [];
			categories.value = types.map(item => ({ catName: item.name, id: item.id }));
			if (types.length > 0) {
				nowId.value = types[0].id;
				pageNum.value = 1;
				pages.value = 0;
				allMusic.value = [];
				loadPage(1, true);
			}
		}).catch(() => {
			typesLoaded.value = false;
		});
	}

	function initIfNeeded(){
		if (!props.active || typesLoaded.value) {
			return;
		}
		getAllTypes();
	}

	function setPlayList(){
		playerStore.setPlaylist(allMusic.value);
	}

	onMounted(() => {
		initIfNeeded();
	})

	watch(() => props.active, (active) => {
		if (active) {
			initIfNeeded();
		}
	})

	onReachBottom(() => {
		if (!props.active || loading.value || pageNum.value >= pages.value) {
			return;
		}
		loadPage(pageNum.value + 1);
	})
</script>

<style >

	.types-page {
		min-height: 100vh;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.pane-wrap {
		flex: 1;
		min-width: 0;
	}

	.pane-slot {
		padding: 24rpx 20rpx 8rpx 0;
	}

	.pane-slot__title {
		display: block;
		font-size: 34rpx;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.pane-slot__desc {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}
</style>
