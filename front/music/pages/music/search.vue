<template>
	<view
		class="search-page"
		:class="{ 'nut-theme-dark': themeStore.isDark }"
		:style="themeStore.themeVars"
	>
		<view class="search-header">
			<view class="back" @click="goBack">
				<nut-icon name="rect-left" size="20"></nut-icon>
			</view>

			<view class="search-input">
				<SearchTopVue
					v-model:keyword="keyword"
					:show-message="false"
					placeholder="搜索歌曲、歌手"
					:input-background="themeStore.palette.border"
					@search="handleSearch"
				/>
			</view>

			<text @click="handleSearch(keyword)" class="cancel" >搜索</text>
		</view>

		<view class="search-body">
			<template v-if="!searched">
				<view v-if="history.length" class="section">
					<view class="section-head">
						<text class="section-title">搜索历史</text>
						<text class="section-action" @click="clearHistory">清空</text>
					</view>
					<view class="chips">
						<view
							v-for="item in history"
							:key="item"
							class="chip"
							@click="search(item)"
						>
							{{ item }}
						</view>
					</view>
				</view>

				<view class="section">
					<view class="section-head">
						<text class="section-title">热门搜索</text>
					</view>

					<view v-if="recommendedKeywords.length" class="hot-group">
						<!-- <text class="hot-group-label is-recommend">推荐</text> -->
						<view class="chips">
							<view
								v-for="item in recommendedKeywords"
								:key="item.id"
								class="chip is-hot"
								@click="search(item.keyword)"
							>
								{{ item.keyword }}
							</view>
							<view
								v-for="item in normalKeywords"
								:key="item.id"
								class="chip"
								@click="search(item.keyword)"
							>
								{{ item.keyword }}
							</view>
						</view>
					</view>

					<!-- <view v-if="normalKeywords.length" class="hot-group"> -->
						<!-- <text class="hot-group-label">普通</text> -->
						<!-- <view class="chips">
							<view
								v-for="item in normalKeywords"
								:key="item.id"
								class="chip"
								@click="search(item.keyword)"
							>
								{{ item.keyword }}
							</view>
						</view> -->
					<!-- </view> -->

					<text v-if="!hotSearchList.length" class="hot-empty">暂无热搜</text>
				</view>
			</template>

			<template v-else>
				<view class="result-head">
					<text class="result-title">搜索结果</text>
					<text class="result-count">{{ results.length }} 首</text>
				</view>

				<view v-if="!results.length" class="empty">
					<nut-icon
						name="search"
						size="50px"
						style="width: 50px;height: 50px;"
						custom-color="var(--app-sub-text-color, #808080)"
					></nut-icon>
					<text class="empty-title">没有找到相关歌曲</text>
					<text class="empty-tip">换个关键词试试</text>
				</view>

				<view @click="setPlayList" v-else class="">
					<MusicItemVue :item="item" v-for="item in results"></MusicItemVue>
				</view>

				<!-- <view v-else class="song-list">
					<view
						v-for="song in results"
						:key="song.id"
						class="song-item"
						@click="playSong(song)"
					>
						<view class="song-cover" :style="{ background: song.cover }">
							<text class="iconfont icon-bofang song-cover-icon"></text>
						</view>
						<view class="song-info">
							<text class="song-title">{{ song.title }}</text>
							<text class="song-meta">{{ song.artist }} · {{ song.album }}</text>
						</view>
						<nut-icon
							name="play-start"
							size="18"
							custom-color="var(--app-sub-text-color, #808080)"
						></nut-icon>
					</view>
				</view> -->
			</template>
		</view>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue'
	import { onLoad, onShow, onReachBottom } from '@dcloudio/uni-app'
	import { useThemeStore } from '@/stores/theme'
	import SearchTopVue from '@/components/SearchTop.vue'
	import MusicItemVue from '../../components/MusicItem.vue'
	import { getHotSearches, searchSongs } from '@/api/music'
	import { usePlayerStore } from '../../stores/player'

	const themeStore = useThemeStore();

	const playerStore = usePlayerStore();

	const HISTORY_KEY = 'music-search-history'

	const keyword = ref('')
	const searched = ref(false)
	const results = ref([])

	const storedHistory = uni.getStorageSync(HISTORY_KEY)
	const history = ref(Array.isArray(storedHistory) ? storedHistory : [])

	const hotSearchList = ref([])
	// 0 普通，1 推荐
	const recommendedKeywords = computed(() => hotSearchList.value.filter(item => item.type === 1))
	const normalKeywords = computed(() => hotSearchList.value.filter(item => item.type !== 1))

	const pageNum = ref(1);

	function loadHotSearches() {
		getHotSearches().then(res => {
			hotSearchList.value = Array.isArray(res) ? res : []
		}).catch(() => {
			hotSearchList.value = []
		})
	}

	// const songs = [
	// 	{ id: 1, title: '晴天', artist: '周杰伦', album: '叶惠美', cover: 'linear-gradient(135deg, #ff9a9e, #fad0c4)' },
	// 	{ id: 2, title: '夜曲', artist: '周杰伦', album: '十一月的萧邦', cover: 'linear-gradient(135deg, #a18cd1, #fbc2eb)' },
	// 	{ id: 3, title: '稻香', artist: '周杰伦', album: '魔杰座', cover: 'linear-gradient(135deg, #f6d365, #fda085)' },
	// 	{ id: 4, title: '起风了', artist: '买辣椒也用券', album: '起风了', cover: 'linear-gradient(135deg, #84fab0, #8fd3f4)' },
	// 	{ id: 5, title: '江南', artist: '林俊杰', album: '第二天堂', cover: 'linear-gradient(135deg, #5ee7df, #b490ca)' },
	// 	{ id: 6, title: '修炼爱情', artist: '林俊杰', album: '因你而在', cover: 'linear-gradient(135deg, #c3cfe2, #f5f7fa)' },
	// 	{ id: 7, title: '孤勇者', artist: '陈奕迅', album: '孤勇者', cover: 'linear-gradient(135deg, #667eea, #764ba2)' },
	// 	{ id: 8, title: '十年', artist: '陈奕迅', album: '黑白灰', cover: 'linear-gradient(135deg, #4facfe, #00f2fe)' },
	// 	{ id: 9, title: '演员', artist: '薛之谦', album: '绅士', cover: 'linear-gradient(135deg, #f093fb, #f5576c)' },
	// 	{ id: 10, title: '平凡之路', artist: '朴树', album: '猎户星座', cover: 'linear-gradient(135deg, #43e97b, #38f9d7)' },
	// 	{ id: 11, title: '光年之外', artist: '邓紫棋', album: '光年之外', cover: 'linear-gradient(135deg, #fa709a, #fee140)' },
	// 	{ id: 12, title: '后来', artist: '刘若英', album: '我等你', cover: 'linear-gradient(135deg, #30cfd0, #330867)' }
	// ]

	onLoad((options) => {
		loadHotSearches()
		if (options && options.keyword) {
			let initial = options.keyword
			try {
				initial = decodeURIComponent(initial)
			} catch (error) {
				// 已解码的文本直接使用
			}
			keyword.value = initial
			search(initial)
		}
	})

	onReachBottom(() => {
		pageNum.value++;

		searchSongs(keyword.value, { page: pageNum.value, size: 20}).then(res => {
			// results.value = [];
			for(var i = 0; i < res.records.length; i++){
				results.value.push(res.records[i]);
			}
		})
	})

	onShow(() => {
		themeStore.applySystemTheme()
	})

	function handleSearch(value) {
		search(value)
	}

	function search(value) {
		const text = String(value || '').trim()
		if (!text) {
			uni.showToast({ title: '请输入搜索内容', icon: 'none' })
			return
		}

		keyword.value = text
		searched.value = true

		// const lowerText = text.toLowerCase()
		// results.value = songs.filter((song) => {
		// 	return [song.title, song.artist, song.album].some((field) => {
		// 		return field.toLowerCase().includes(lowerText)
		// 	})
		// })
		pageNum.value = 1;

		searchSongs(keyword.value, { page: pageNum.value, size: 20}).then(res => {
			results.value = [];
			for(var i = 0; i < res.records.length; i++){
				results.value.push(res.records[i]);
			}
		})

		addHistory(text)
	}

	function addHistory(text) {
		const list = [text, ...history.value.filter(item => item !== text)].slice(0, 10)
		history.value = list
		uni.setStorageSync(HISTORY_KEY, list)
	}

	function clearHistory() {
		uni.showModal({
			title: '清空搜索历史',
			content: '确定要清空全部搜索历史吗？',
			success: (res) => {
				if (res.confirm) {
					history.value = []
					uni.removeStorageSync(HISTORY_KEY)
				}
			}
		})
	}

	function playSong(song) {
		uni.showToast({
			title: `播放：${song.title}`,
			icon: 'none'
		})
	}

	function goBack() {
		uni.navigateBack({
			fail: () => {
				uni.reLaunch({ url: '/pages/index/index' })
			}
		})
	}

	function setPlayList(){
		playerStore.setPlaylist(results.value);
	}
</script>

<style scoped>
	.search-page {
		min-height: 100vh;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.search-header {
		position: sticky;
		top: 0;
		z-index: 20;
		display: flex;
		align-items: center;
		padding: calc(var(--status-bar-height, 0px) + env(safe-area-inset-top, 0px)) 20rpx 0rpx;
		background-color: var(--app-bg, #f7f8fa);
		padding-left: 10px;
		padding-right: 10px;
	}

	.back {
		display: flex;
		flex-shrink: 0;
		align-items: center;
		justify-content: center;
		width: 56rpx;
		height: 56rpx;
	}

	.search-input {
		flex: 1;
		min-width: 0;
	}

	.search-input > view {
		padding-right: 0;
	}

	.cancel {
		flex-shrink: 0;
		margin-left: 12rpx;
		font-size: 28rpx;
		/* color: var(--app-sub-text-color, #808080); */
	}

	.search-body {
		padding: 16rpx 24rpx calc(60rpx + env(safe-area-inset-bottom));
	}

	.section {
		margin-top: 24rpx;
	}

	.section-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 20rpx;
	}

	.section-title {
		font-size: 30rpx;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.section-action {
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.chips {
		display: flex;
		flex-wrap: wrap;
	}

	.chip {
		margin: 0 16rpx 16rpx 0;
		padding: 12rpx 28rpx;
		border: 1rpx solid var(--app-border-color, #ebedf0);
		border-radius: 999rpx;
		background-color: var(--app-card-bg, #ffffff);
		color: var(--app-text-color, #1a1a1a);
		font-size: 24rpx;
	}

	.chip.is-hot {
		border-color: var(--nut-primary-color, #fa2c19);
		color: var(--nut-primary-color, #fa2c19);
	}

	.hot-group {
		margin-bottom: 8rpx;
	}

	.hot-group-label {
		display: block;
		margin-bottom: 14rpx;
		font-size: 22rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.hot-group-label.is-recommend {
		font-weight: 600;
		color: var(--nut-primary-color, #fa2c19);
	}

	.hot-empty {
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.result-head {
		display: flex;
		align-items: baseline;
		justify-content: space-between;
		margin: 16rpx 0 20rpx;
	}

	.result-title {
		font-size: 32rpx;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.result-count {
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.song-list {
		display: flex;
		flex-direction: column;
	}

	.song-item {
		display: flex;
		align-items: center;
		margin-bottom: 16rpx;
		padding: 18rpx;
		border: 1rpx solid var(--app-border-color, #ebedf0);
		border-radius: 24rpx;
		background-color: var(--app-card-bg, #ffffff);
	}

	.song-cover {
		display: flex;
		flex-shrink: 0;
		align-items: center;
		justify-content: center;
		width: 88rpx;
		height: 88rpx;
		border-radius: 20rpx;
	}

	.song-cover-icon {
		font-size: 32rpx;
		color: #ffffff;
	}

	.song-info {
		flex: 1;
		min-width: 0;
		margin: 0 20rpx;
	}

	.song-title {
		display: block;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
		font-size: 28rpx;
		font-weight: 600;
		color: var(--app-text-color, #1a1a1a);
	}

	.song-meta {
		display: block;
		overflow: hidden;
		margin-top: 8rpx;
		white-space: nowrap;
		text-overflow: ellipsis;
		font-size: 22rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.empty {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding-top: 140rpx;
	}

	.empty-title {
		margin-top: 24rpx;
		font-size: 28rpx;
		color: var(--app-text-color, #1a1a1a);
	}

	.empty-tip {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--app-sub-text-color, #808080);
	}
</style>
