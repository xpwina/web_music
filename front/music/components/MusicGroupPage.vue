<template>
	<view>
		<MusicGroupListItemVue class="px-20" :item="item" v-for="item in allMusicGroup" :key="item.id"></MusicGroupListItemVue>
	</view>
</template>

<script setup>
	import { onReachBottom } from '@dcloudio/uni-app';
	import { onMounted, onUnmounted, ref, watch } from 'vue';
	import MusicGroupListItemVue from './MusicGroupListItem.vue';
	import { getRandomSongLists } from '@/api/music'

	const props = defineProps({
		type: {
			type: String,
			default: ''
		},
		id: {
			type: Number,
			default: 0
		},
		active: {
			type: Boolean,
			default: true
		}
	});

	const randomNum = ref(0);
	const page = ref(0);
	const pages = ref(0);
	const loading = ref(false);

	const allMusicGroup = ref([]);

	function getRandom(){
		return parseInt(Math.random() * 100000);
	}

	function loadPage(targetPage){
		if (loading.value) {
			return;
		}
		loading.value = true;
		getRandomSongLists({
			page: targetPage,
			size: 20,
			seed: randomNum.value
		}).then(res => {
			const records = (res && res.records) || [];
			allMusicGroup.value = targetPage === 1 ? records : allMusicGroup.value.concat(records);
			page.value = targetPage;
			pages.value = (res && res.pages) || 0;
		}).catch(() => {
		}).finally(() => {
			loading.value = false;
		});
	}

	function loadFirstPageIfNeeded(){
		if (!props.active || props.type !== 'prefer' || loading.value || page.value > 0) {
			return;
		}
		if (!randomNum.value) {
			randomNum.value = getRandom();
		}
		loadPage(1);
	}

	// onReachBottom 注册在页面上，组件卸载后钩子仍会触发，用该标记阻止失效组件继续请求
	let alive = false;

	onMounted(() => {
		alive = true;
		loadFirstPageIfNeeded();
	});

	onUnmounted(() => {
		alive = false;
	});

	watch(() => props.active, (active) => {
		if (active) {
			loadFirstPageIfNeeded();
		}
	});

	onReachBottom(() => {
		if (!alive || !props.active || props.type !== 'prefer' || loading.value) {
			return;
		}
		if (page.value === 0) {
			loadFirstPageIfNeeded();
			return;
		}
		if (page.value >= pages.value) {
			return;
		}
		loadPage(page.value + 1);
	});
</script>

<style scoped>

</style>
