<template>
	<view class="help-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top title="帮助与反馈" left-show @click-back="back"></nut-navbar>

		<view class="section">
			<text class="section-title">常见问题</text>
			<view class="card">
				<view v-for="(item, index) in helps" :key="item.id || index" class="help-item">
					<text class="help-question">{{ item.title }}</text>
					<text class="help-answer">{{ item.content }}</text>
				</view>
				<nut-empty v-if="helps.length === 0" description="暂无帮助内容"></nut-empty>
			</view>
		</view>

		<view class="section">
			<text class="section-title">意见反馈</text>
			<view class="card feedback-card">
				<nut-textarea
					v-model="feedbackContent"
					placeholder="请描述你遇到的问题或建议"
					:max-length="500"
					limit-show
				/>
				<view class="contact-row">
					<nut-input
						v-model="contact"
						placeholder="联系方式（选填）"
						:max-length="100"
					/>
				</view>
				<nut-button
					type="primary"
					style="width: 100%; height: 42px; margin-top: 12px;"
					:loading="submitting"
					@click="submit"
				>
					提交反馈
				</nut-button>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { onMounted, ref } from 'vue';
	import { getHelpList, submitFeedback } from '@/api/music';
	import { useAuthStore } from '@/stores/auth';
	import { useThemeStore } from '@/stores/theme';

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	const helps = ref([]);
	const feedbackContent = ref('');
	const contact = ref('');
	const submitting = ref(false);

	onMounted(() => {
		loadHelps();
	});

	function back() {
		uni.navigateBack();
		// if (getCurrentPages().length > 1) {
		// 	uni.navigateBack();
		// 	return;
		// }
		// uni.reLaunch({ url: '/pages/index/index' });
	}

	function loadHelps() {
		getHelpList().then(res => {
			helps.value = (res || [])
				.filter(item => item && item.content)
				.map(item => ({
					id: item.id,
					title: '帮助内容',
					content: item.content
				}));
		}).catch(() => {
			helps.value = [];
		});
	}

	function submit() {
		const content = feedbackContent.value.trim();
		if (!content) {
			uni.showToast({ title: '请填写反馈内容', icon: 'none' });
			return;
		}
		if (!authStore.token) {
			uni.showToast({ title: '请先登录', icon: 'none' });
			setTimeout(() => {
				uni.navigateTo({ url: '/pages/user/login' });
			}, 300);
			return;
		}
		submitting.value = true;
		submitFeedback({ content, contact: contact.value.trim() }, authStore.token).then(() => {
			feedbackContent.value = '';
			contact.value = '';
			uni.showToast({ title: '反馈已提交，感谢你的建议', icon: 'none' });
		}).catch(err => {
			uni.showToast({ title: err.message || '提交失败', icon: 'none' });
		}).finally(() => {
			submitting.value = false;
		});
	}
</script>

<style scoped>
	.help-page {
		min-height: 100vh;
		padding: 12px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.section {
		margin-top: 14px;
	}

	.section:first-of-type {
		margin-top: 4px;
	}

	.section-title {
		display: block;
		margin: 0 2px 8px;
		font-size: 15px;
		font-weight: 700;
	}

	.card {
		padding: 4px 14px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.help-item {
		padding: 12px 0;
	}

	.help-item + .help-item {
		border-top: 1px solid var(--app-border-color, #ebedf0);
	}

	.help-question {
		display: block;
		font-size: 14px;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.help-answer {
		display: block;
		margin-top: 6px;
		font-size: 12px;
		line-height: 18px;
		color: var(--app-sub-text-color, #808080);
	}

	.feedback-card {
		padding: 12px 14px 14px;
	}

	.contact-row {
		margin-top: 10px;
		padding: 4px 10px;
		border: 1px solid var(--app-border-color, #ebedf0);
		border-radius: 8px;
	}
</style>
