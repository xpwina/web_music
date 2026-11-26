<template>
	<nut-popup
		:visible="modelValue"
		position="bottom"
		round
		:style="{ backgroundColor: 'var(--app-card-bg, #ffffff)' }"
		@update:visible="handleVisibleChange"
	>
		<view class="edit-dialog">
			<view class="edit-dialog__handle"></view>

			<view class="edit-dialog__header">
				<text class="edit-dialog__title">{{ title }}</text>
				<text class="edit-dialog__cancel" @click="handleCancel">{{ cancelText }}</text>
			</view>

			<view class="edit-dialog__body">
				<view class="edit-dialog__field" :class="{ 'is-error': error }">
					<input
						v-model="text"
						class="edit-dialog__input"
						:focus="inputFocus"
						:placeholder="placeholder"
						placeholder-style="color: #9aa0a6"
						:maxlength="maxlength"
						confirm-type="done"
						@confirm="handleConfirm"
						@input="error = ''"
					/>
					<text
						v-if="clearable && text"
						class="edit-dialog__clear"
						@click="text = ''"
					>×</text>
				</view>

				<view class="edit-dialog__meta">
					<text class="edit-dialog__error">{{ error }}</text>
					<text class="edit-dialog__count">{{ text.length }}/{{ maxlength }}</text>
				</view>
			</view>

			<view class="edit-dialog__footer">
				<nut-button
					type="primary"
					style="width: 100%;"
					:loading="loading"
					:disabled="loading"
					@click="handleConfirm"
				>
					{{ confirmText }}
				</nut-button>
			</view>
		</view>
	</nut-popup>
</template>

<script setup>
	import { computed, ref, watch } from 'vue'

	const props = defineProps({
		modelValue: {
			type: Boolean,
			default: false
		},
		title: {
			type: String,
			default: '编辑'
		},
		initialValue: {
			type: String,
			default: ''
		},
		placeholder: {
			type: String,
			default: '请输入内容'
		},
		maxlength: {
			type: Number,
			default: 50
		},
		confirmText: {
			type: String,
			default: '保存'
		},
		cancelText: {
			type: String,
			default: '取消'
		},
		required: {
			type: Boolean,
			default: true
		},
		clearable: {
			type: Boolean,
			default: true
		},
		loading: {
			type: Boolean,
			default: false
		},
		autoFocus: {
			type: Boolean,
			default: true
		}
	})

	const emit = defineEmits(['update:modelValue', 'confirm', 'cancel'])

	const text = ref('')
	const error = ref('')

	const inputFocus = computed(() => props.autoFocus && props.modelValue)

	watch(
		() => props.modelValue,
		(visible) => {
			if (!visible) {
				return
			}
			text.value = props.initialValue || ''
			error.value = ''
		}
	)

	function handleVisibleChange(visible) {
		emit('update:modelValue', visible)
	}

	function handleCancel() {
		emit('cancel')
		emit('update:modelValue', false)
	}

	function handleConfirm() {
		const value = String(text.value || '').trim()
		if (props.required && !value) {
			error.value = '内容不能为空'
			return
		}
		error.value = ''
		emit('confirm', value)
	}
</script>

<style scoped>
	.edit-dialog {
		padding: 12rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));
		color: var(--app-text-color, #1a1a1a);
	}

	.edit-dialog__handle {
		width: 72rpx;
		height: 8rpx;
		margin: 0 auto 24rpx;
		border-radius: 999rpx;
		background: var(--app-border-color, #ebedf0);
	}

	.edit-dialog__header {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		height: 80rpx;
	}

	.edit-dialog__title {
		font-size: 32rpx;
		font-weight: 700;
		color: var(--app-text-color, #1a1a1a);
	}

	.edit-dialog__cancel {
		position: absolute;
		right: 0;
		font-size: 28rpx;
		color: var(--app-sub-text-color, #808080);
	}

	.edit-dialog__body {
		margin-top: 24rpx;
	}

	.edit-dialog__field {
		display: flex;
		align-items: center;
		padding: 20rpx 24rpx;
		border: 2rpx solid var(--app-border-color, #ebedf0);
		border-radius: 20rpx;
		background: var(--app-bg, #f7f8fa);
		transition: border-color 0.2s, box-shadow 0.2s;
	}

	.edit-dialog__field:focus-within {
		border-color: var(--nut-primary-color, #31c27c);
		box-shadow: 0 0 0 4rpx rgba(49, 194, 124, 0.12);
	}

	.edit-dialog__field.is-error {
		border-color: #ee0a24;
	}

	.edit-dialog__input {
		flex: 1;
		min-width: 0;
		height: 44rpx;
		font-size: 30rpx;
		color: var(--app-text-color, #1a1a1a);
		background: transparent;
	}

	.edit-dialog__clear {
		padding-left: 16rpx;
		font-size: 36rpx;
		line-height: 1;
		color: var(--app-sub-text-color, #808080);
	}

	.edit-dialog__meta {
		display: flex;
		align-items: center;
		min-height: 32rpx;
		margin-top: 10rpx;
		padding: 0 4rpx;
		font-size: 22rpx;
	}

	.edit-dialog__error {
		color: #ee0a24;
	}

	.edit-dialog__count {
		margin-left: auto;
		color: var(--app-sub-text-color, #808080);
	}

	.edit-dialog__footer {
		margin-top: 28rpx;
	}
</style>
