<template>
	<view
		class="page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<SearchTopVue
			@inputClick="jumpSearch"
			:input-background="themeStore.palette.border"
			@search="handleSearch"
			style="position: sticky;top: env(safe-area-inset-top, 0px);z-index: 10;"
			:style="{backgroundColor: themeStore.themeVars['--app-bg']}"
		/>
		<IndexBannerVue @click="jumpUrl($event)" />

		<MusicListVue v-if="authStore.token" type="my_song" title="我的收藏" class="px-20"></MusicListVue>

		<MusicListVue type="new_song" title="新歌推荐" class="px-20"></MusicListVue>

		<MusicListVue type="most_play" title="最多播放" class="px-20"></MusicListVue>

		<MusicListVue type="most_collect" title="最多收藏" class="px-20"></MusicListVue>

		<MusicGroupListVue type="prefer_music_group" title="推荐歌单" class="px-20"></MusicGroupListVue>

		<MusicGroupListVue type="hot_music_group" title="热门歌单" class="px-20"></MusicGroupListVue>

		<!-- <view class="px-20">
			<text class="text-18px font-bold">推荐歌曲</text>
			<MusicItemVue v-for="i in 10"></MusicItemVue>
		</view> -->
	</view>
</template>

<script setup>
	import { useThemeStore } from '@/stores/theme'
	import { onShow } from '@dcloudio/uni-app'
	import SearchTopVue from '../../components/SearchTop.vue'

	import IndexBannerVue from '../../components/IndexBanner.vue'
	import MusicListVue from '../../components/MusicList.vue'
	import MusicGroupListVue from '../../components/MusicGroupList.vue'

	import MusicItemVue from '../../components/MusicItem.vue'
	import { useAuthStore } from '../../stores/auth'

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	onShow(() => {
		themeStore.applySystemTheme()
	})

	function jumpUrl(link){
		if(!link){
			return;
		}
		if(link.startsWith('http')){
			// #ifdef H5
			window.open(link);
			// #endif
		} else {
			uni.navigateTo({
				url: link
			})
		}
	}

	function handleSearch(keyword) {
		const term = String(keyword || '').trim()
		uni.navigateTo({
			url: '/pages/music/search' + (term ? '?keyword=' + encodeURIComponent(term) : '')
		})
	}

	function log(e) {
		console.log(e);
	}

	function jumpSearch() {
		uni.navigateTo({
			url: '/pages/music/search'
		})
	}
</script>

<style scoped>
	.page {
		min-height: 100vh;
		padding-top: env(safe-area-inset-top, 0px);
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
	}
</style>

