<template>
	<view class="music-bar" :style="{ '--nut-tab-pane-padding': '0px' }">
		<nut-tabs @change="onChange" v-model="value" title-gutter="10" auto-height title-scroll>
			<nut-tab-pane title="推荐" pane-key="推荐" style="background-color: transparent;">
				<MusicPageVue type="prefer" v-if="activeIndex == 0"></MusicPageVue>
				<!-- <MusicPageVue type="prefer" :active="active && activeIndex === 0"></MusicPageVue> -->
			</nut-tab-pane>
			<nut-tab-pane title="分类" pane-key="分类" style="background-color: transparent;">
				<typesVue v-if="activeIndex == 1"></typesVue>
			</nut-tab-pane>
			<nut-tab-pane title="歌单" pane-key="歌单" style="background-color: transparent;">
				<MusicGroupPageVue type="prefer" v-if="activeIndex == 2"></MusicGroupPageVue>
				<!-- <MusicGroupPageVue type="prefer" :active="active && activeIndex === 2"></MusicGroupPageVue> -->
			</nut-tab-pane>
			<!-- <nut-tab-pane title="推荐2" pane-key="推荐2" style="background-color: transparent;">

			</nut-tab-pane>
			<nut-tab-pane title="推荐3" pane-key="推荐3" style="background-color: transparent;">

			</nut-tab-pane>
			<nut-tab-pane title="推荐4" pane-key="推荐4" style="background-color: transparent;">

			</nut-tab-pane>
			<nut-tab-pane title="推荐5" pane-key="推荐5" style="background-color: transparent;">

			</nut-tab-pane> -->

		</nut-tabs>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue'
	import typesVue from '../pages/music/types.vue'
	import MusicPageVue from './MusicPage.vue'
	import MusicGroupPageVue from './MusicGroupPage.vue'

	defineProps({
		active: {
			type: Boolean,
			default: true
		}
	})

	const list = ref([
		{ name: '推荐' },
		{ name: '分类' },
		{ name: '歌单' }
	])

	const value = ref(list.value[0].name)

	const activeIndex = computed(() => {
		const index = list.value.findIndex(item => item.name === value.value)
		return index < 0 ? 0 : index
	})

	function onChange(){
		uni.pageScrollTo({
			scrollTop: 0,
			duration: 0
		})
	}
</script>

<style scoped>
/* 吸顶：clip 不会创建滚动容器，sticky 仍相对页面生效，同时裁剪横向溢出的页签轨道。
   不要用 overflow: hidden，它会创建滚动容器导致 ios Safari 下切换后的分类/歌单内容不渲染。 */
:deep(.nut-tabs) {
  overflow: clip;
}

.music-bar {
  min-height: 100vh;
  padding-top: env(safe-area-inset-top, 0px);
  box-sizing: border-box;
  background-color: var(--app-bg, #f7f8fa);
}

/* 标签栏吸顶 */
:deep(.nut-tabs__titles) {
  position: sticky;
  top: env(safe-area-inset-top, 0px);
  z-index: 10;
  background: var(--app-card-bg, #fff);
}
</style>
