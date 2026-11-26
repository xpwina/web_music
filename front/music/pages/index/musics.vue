<template>
	<MusicBar :active="active"></MusicBar>
</template>

<script setup>
	import MusicBar from '../../components/MusicBar.vue'

	defineProps({
		active: {
			type: Boolean,
			default: true
		}
	})
</script>

<style scoped>
</style>
