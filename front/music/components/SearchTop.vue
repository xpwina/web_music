<template>
	<view class="flex items-center justify-center p-r-[20px]">
		<nut-searchbar
			v-model="innerKeyword"
			:placeholder="placeholder"
			@search="handleSearch"
			background="transparent"
			:input-background="inputBackground"
			@click="clickSearch"
		/>

		<nut-badge @click="jumpMessage()" v-if="showMessage" class="m-t-12" :value="messageValue">
			<nut-icon size="20px" name="comment"></nut-icon>
		</nut-badge>

	</view>
</template>

<script setup>
	import { ref, watch, onMounted } from 'vue';
	import { getMyUnreadMessageCount } from '../api/music';
	import { useAuthStore } from '../stores/auth';

	const authStore = useAuthStore();

	const messageValue = ref(0);

	const props = defineProps({
		placeholder: {
			type: String,
			default: '搜索音乐'
		},
		keyword: {
			type: String,
			default: ''
		},
		inputBackground: {
			type: String,
			default: ''
		},
		// messageValue: {
		// 	type: Number,
		// 	default: 0
		// },
		showMessage: {
			type: Boolean,
			default: true
		}
	})

	const emit = defineEmits(['update:keyword', 'search', 'inputClick']);

	const innerKeyword = ref(props.keyword);

	function clickSearch(){
		emit('inputClick');
	}

	function jumpMessage(){
		uni.navigateTo({
			url: '/pages/user/messages'
		})
	}

	watch(
		() => props.keyword,
		(value) => {
			innerKeyword.value = value
		}
	)

	watch(innerKeyword, (value) => {
		emit('update:keyword', value)
	})

	function handleSearch(value) {
		emit('search', value)
	}

	onMounted(() => {
		getMyUnreadMessageCount(authStore.token).then(res => {
			messageValue.value = res;
		});
	})
</script>

<style>

</style>
