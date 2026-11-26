<template>
	<view @click="playMusic" class="">
		<view v-show="isPlaying == true" class="flex items-center justify-between py-10px">
			<text style="color: var(--nut-primary-color);" class="text-15px">{{ item.name }}</text>
			<nut-icon size="12px" name="close"></nut-icon>
		</view>
		<view v-show="isPlaying == false" class="flex items-center justify-between py-10px">
			<text class="text-15px">{{ item.name }}</text>
			<nut-icon @click.stop="deleteMusic" size="12px" name="close"></nut-icon>
		</view>
	</view>

</template>

<script setup>

	const props = defineProps({
		isPlaying: {
			type: Boolean,
			default: false
		},
		item: {
			type: Object,
			default: {}
		}
	})

	const emit = defineEmits(['onDelete', 'onPlay']);

	function deleteMusic(){
		emit('onDelete', props.item);
	}

	function playMusic(){
		emit('onPlay', props.item);
	}
</script>

<style scoped>

</style>
