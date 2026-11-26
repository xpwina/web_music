<template>
	<nut-popup
		:visible="modelValue"
		position="bottom"
		round
		:style="{ backgroundColor: 'var(--app-card-bg, #ffffff)' }"
		@update:visible="handleVisibleChange"
	>
		<view class="cropper" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
			<view class="cropper-head">
				<text class="cropper-cancel" @click="handleCancel">取消</text>
				<text class="cropper-title">{{ title }}</text>
				<text class="cropper-confirm" @click="handleConfirm">确定</text>
			</view>

			<view class="cropper-body">
				<view
					class="cropper-viewport"
					@touchstart="onDragStart"
					@touchmove.stop.prevent="onDragMove"
					@touchend="onDragEnd"
					@touchcancel="onDragEnd"
					@mousedown="onDragStart"
					@mousemove="onDragMove"
					@mouseup="onDragEnd"
					@mouseleave="onDragEnd"
				>
					<image
						v-if="imageSrc"
						class="cropper-image"
						:src="imageSrc"
						:style="imageStyle"
						mode="scaleToFill"
					></image>
					<view class="cropper-grid">
						<view class="grid-line grid-line--v1"></view>
						<view class="grid-line grid-line--v2"></view>
						<view class="grid-line grid-line--h1"></view>
						<view class="grid-line grid-line--h2"></view>
					</view>
					<view class="cropper-frame"></view>
				</view>

				<view class="cropper-zoom">
					<nut-icon name="minus" size="14px"></nut-icon>
					<view class="cropper-slider">
						<nut-range v-model="zoom" :min="1" :max="3" :step="0.01" />
					</view>
					<nut-icon name="plus" size="14px"></nut-icon>
				</view>
				<text class="cropper-tip">拖动图片调整位置，滑动缩放</text>
			</view>

			<canvas
				:id="canvasId"
				:canvas-id="canvasId"
				class="cropper-canvas"
				:style="{ width: outputSize + 'px', height: outputSize + 'px' }"
			></canvas>
		</view>
	</nut-popup>
</template>

<script setup>
	import { computed, getCurrentInstance, ref, watch } from 'vue'
	import { useThemeStore } from '@/stores/theme'

	const VIEW_SIZE = 280

	const props = defineProps({
		modelValue: {
			type: Boolean,
			default: false
		},
		src: {
			type: String,
			default: ''
		},
		title: {
			type: String,
			default: '裁剪图片'
		},
		outputSize: {
			type: Number,
			default: 512
		}
	})

	const emit = defineEmits(['update:modelValue', 'confirm', 'cancel'])

	const themeStore = useThemeStore()
	const instance = getCurrentInstance()

	const canvasId = 'avatar-cropper-canvas'
	const imageSrc = ref('')
	const imageWidth = ref(0)
	const imageHeight = ref(0)
	const zoom = ref(1)
	const offsetX = ref(0)
	const offsetY = ref(0)
	const dragging = ref(false)
	const dragStartX = ref(0)
	const dragStartY = ref(0)
	const dragOriginX = ref(0)
	const dragOriginY = ref(0)

	const baseScale = computed(() => {
		if (!imageWidth.value || !imageHeight.value) {
			return 1
		}
		return VIEW_SIZE / Math.min(imageWidth.value, imageHeight.value)
	})

	const displayScale = computed(() => baseScale.value * zoom.value)

	const imageStyle = computed(() => ({
		width: (imageWidth.value * displayScale.value) + 'px',
		height: (imageHeight.value * displayScale.value) + 'px',
		transform: `translate(-50%, -50%) translate(${offsetX.value}px, ${offsetY.value}px)`
	}))

	watch(() => props.modelValue, (visible) => {
		if (visible && props.src) {
			loadImage()
		}
	})

	watch(zoom, () => {
		clampOffset()
	})

	function loadImage() {
		imageSrc.value = props.src
		imageWidth.value = 0
		imageHeight.value = 0
		zoom.value = 1
		offsetX.value = 0
		offsetY.value = 0
		uni.getImageInfo({
			src: props.src,
			success: (res) => {
				imageWidth.value = res.width || 0
				imageHeight.value = res.height || 0
			},
			fail: () => {
				uni.showToast({ title: '图片读取失败', icon: 'none' })
			}
		})
	}

	function clampOffset() {
		if (!imageWidth.value || !imageHeight.value) {
			return
		}
		const maxX = Math.max((imageWidth.value * displayScale.value - VIEW_SIZE) / 2, 0)
		const maxY = Math.max((imageHeight.value * displayScale.value - VIEW_SIZE) / 2, 0)
		offsetX.value = Math.min(Math.max(offsetX.value, -maxX), maxX)
		offsetY.value = Math.min(Math.max(offsetY.value, -maxY), maxY)
	}

	function getPoint(event) {
		const touch = (event.touches && event.touches[0])
			|| (event.changedTouches && event.changedTouches[0])
		if (touch) {
			return { x: touch.clientX, y: touch.clientY }
		}
		if (event.clientX != null) {
			return { x: event.clientX, y: event.clientY }
		}
		return null
	}

	function onDragStart(event) {
		const point = getPoint(event)
		if (!point) {
			return
		}
		dragging.value = true
		dragStartX.value = point.x
		dragStartY.value = point.y
		dragOriginX.value = offsetX.value
		dragOriginY.value = offsetY.value
	}

	function onDragMove(event) {
		if (!dragging.value) {
			return
		}
		const point = getPoint(event)
		if (!point) {
			return
		}
		offsetX.value = dragOriginX.value + (point.x - dragStartX.value)
		offsetY.value = dragOriginY.value + (point.y - dragStartY.value)
		clampOffset()
	}

	function onDragEnd() {
		dragging.value = false
	}

	function handleVisibleChange(visible) {
		emit('update:modelValue', visible)
	}

	function handleCancel() {
		emit('cancel')
		emit('update:modelValue', false)
	}

	function handleConfirm() {
		if (!imageWidth.value || !imageHeight.value || !imageSrc.value) {
			return
		}
		const scale = displayScale.value
		const cropSize = VIEW_SIZE / scale
		let sx = imageWidth.value / 2 - offsetX.value / scale - cropSize / 2;
		let sy = imageHeight.value / 2 - offsetY.value / scale - cropSize / 2;
		sx = Math.min(Math.max(sx, 0), Math.max(imageWidth.value - cropSize, 0))
		sy = Math.min(Math.max(sy, 0), Math.max(imageHeight.value - cropSize, 0))

		const ctx = uni.createCanvasContext(canvasId, instance && instance.proxy)
		ctx.drawImage(imageSrc.value, sx, sy, cropSize, cropSize, 0, 0, props.outputSize, props.outputSize)
		ctx.draw(false, () => {
			uni.canvasToTempFilePath({
				canvasId,
				x: 0,
				y: 0,
				width: props.outputSize,
				height: props.outputSize,
				destWidth: props.outputSize,
				destHeight: props.outputSize,
				fileType: 'jpg',
				quality: 0.92,
				success: (res) => {
					emit('confirm', res.tempFilePath)
					emit('update:modelValue', false)
				},
				fail: () => {
					uni.showToast({ title: '裁剪失败', icon: 'none' })
				}
			}, instance && instance.proxy)
		})
	}
</script>

<style scoped>
	.cropper {
		padding: 10px 15px calc(18px + env(safe-area-inset-bottom));
		color: var(--app-text-color, #1a1a1a);
	}

	.cropper-head {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		height: 44px;
	}

	.cropper-title {
		font-size: 16px;
		font-weight: 700;
	}

	.cropper-cancel {
		position: absolute;
		left: 0;
		font-size: 14px;
		color: var(--app-sub-text-color, #808080);
	}

	.cropper-confirm {
		position: absolute;
		right: 0;
		font-size: 14px;
		font-weight: 700;
		color: var(--nut-primary-color, #31c27c);
	}

	.cropper-body {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding-top: 8px;
	}

	.cropper-viewport {
		position: relative;
		width: 280px;
		height: 280px;
		overflow: hidden;
		background-color: #000000;
		touch-action: none;
	}

	.cropper-image {
		position: absolute;
		top: 50%;
		left: 50%;
		display: block;
		max-width: none;
		user-select: none;
		pointer-events: none;
	}

	.cropper-grid {
		position: absolute;
		top: 0;
		right: 0;
		bottom: 0;
		left: 0;
		pointer-events: none;
	}

	.grid-line {
		position: absolute;
		background-color: rgba(255, 255, 255, 0.35);
	}

	.grid-line--v1 {
		top: 0;
		bottom: 0;
		left: 33.33%;
		width: 1px;
	}

	.grid-line--v2 {
		top: 0;
		bottom: 0;
		left: 66.66%;
		width: 1px;
	}

	.grid-line--h1 {
		left: 0;
		right: 0;
		top: 33.33%;
		height: 1px;
	}

	.grid-line--h2 {
		left: 0;
		right: 0;
		top: 66.66%;
		height: 1px;
	}

	.cropper-frame {
		position: absolute;
		top: 0;
		right: 0;
		bottom: 0;
		left: 0;
		border: 2px solid rgba(255, 255, 255, 0.9);
		pointer-events: none;
	}

	.cropper-zoom {
		display: flex;
		align-items: center;
		width: 260px;
		margin-top: 16px;
	}

	.cropper-slider {
		flex: 1;
		margin: 0 10px;
	}

	.cropper-tip {
		margin-top: 8px;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.cropper-canvas {
		position: fixed;
		left: -9999px;
		top: 0;
	}
</style>
