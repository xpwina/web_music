<template>
	<homeVue v-show="index == 0"></homeVue>

	<musicsVue v-show="index == 1" :active="index == 1"></musicsVue>

	<myVue v-show="index == 2"></myVue>

	<view style="width: 100vw;height: 50px;"></view>

	<MusicPlayBarVue style="position: fixed;bottom: calc(50px + env(safe-area-inset-bottom, 0px));"></MusicPlayBarVue>

	<nut-tabbar v-model="index" :placeholder="true" :bottom="true" safe-area-inset-bottom>
		<nut-tabbar-item tab-title="首页">
			<template #icon>
				<nut-icon name="home"></nut-icon>
			</template>
		</nut-tabbar-item>
		<nut-tabbar-item tab-title="曲库">
			<template #icon>
				<nut-icon name="category"></nut-icon>
			</template>
		</nut-tabbar-item>
		<nut-tabbar-item tab-title="我的">
			<template #icon>
				<nut-icon name="my"></nut-icon>
			</template>
		</nut-tabbar-item>

	</nut-tabbar>
</template>

<script setup>
	import { ref } from 'vue';
	import homeVue from './home.vue';
	import musicsVue from './musics.vue';
	import MusicPlayBarVue from '../../components/MusicPlayBar.vue'
	import myVue from './my.vue'

	const index = ref(0)
</script>

<style scoped>

</style>
