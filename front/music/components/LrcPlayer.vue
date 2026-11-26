<template>
	<view class="lrc-player" :style="{ height: heightStyle }">
		<scroll-view
			v-if="lyrics.length"
			class="lrc-scroll"
			scroll-y
			:scroll-top="scrollTop"
			:scroll-with-animation="true"
			:show-scrollbar="false"
		>
			<view :style="{ height: spacerHeight + 'px' }"></view>

			<view
				v-for="(line, index) in lyrics"
				:key="line.time + '-' + index"
				class="lrc-line"
				:class="{
					'is-active': activeTime >= 0 && line.time === activeTime,
					'is-passed': activeTime >= 0 && line.time < activeTime
				}"
				@click="handleLineClick(line)"
			>
				<text class="lrc-text">{{ line.text }}</text>
			</view>

			<view :style="{ height: spacerHeight + 'px' }"></view>
		</scroll-view>

		<view
			v-else
			class="lrc-empty"
		>
			<text>暂无歌词</text>
		</view>

		<view class="lrc-mask lrc-mask--top"></view>
		<view class="lrc-mask lrc-mask--bottom"></view>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, nextTick, onMounted, ref, watch } from 'vue'

	const props = defineProps({
		/** LRC 歌词文本 */
		lrc: {
			type: String,
			default: ''
		},
		/** 当前播放时间，单位：秒 */
		currentTime: {
			type: Number,
			default: 0
		},
		/** 歌词区域高度：数字按 px，字符串按 CSS 处理 */
		height: {
			type: [Number, String],
			default: 260
		}
	})

	const emit = defineEmits(['seek'])

	// 与 CSS 中 .lrc-line 的高度保持一致
	const lineHeightPx = 40

	const instance = getCurrentInstance()
	const measuredHeightPx = ref(0)

	const heightStyle = computed(() => {
		return typeof props.height === 'number' ? props.height + 'px' : props.height
	})

	const containerHeightPx = computed(() => {
		if (measuredHeightPx.value > 0) {
			return measuredHeightPx.value
		}
		return typeof props.height === 'number' ? props.height : 0
	})

	const spacerHeight = computed(() => {
		return Math.max(0, (containerHeightPx.value - lineHeightPx) / 2)
	})

	const lyrics = computed(() => parseLrc(props.lrc))

	const activeIndex = computed(() => {
		const time = Number(props.currentTime) || 0
		for (let i = lyrics.value.length - 1; i >= 0; i--) {
			const line = lyrics.value[i]
			if (line.time >= 0 && line.time <= time) {
				return i
			}
		}
		return -1
	})

	const scrollTop = computed(() => {
		return activeIndex.value < 0 ? 0 : activeIndex.value * lineHeightPx
	})

	const activeTime = computed(() => {
		return activeIndex.value >= 0 ? lyrics.value[activeIndex.value].time : -1
	})

	function parseLrc(text) {
		if (!text) {
			return []
		}

		const timedLines = []
		const plainLines = []
		const timeTag = /\[(\d{1,2}):(\d{1,2})(?:[.:](\d{1,3}))?\]/g
		const metaTag = /^\[(ti|ar|al|by|offset|re|ve):.*\]$/i
		const lines = text.split(/\r?\n/)

		lines.forEach((rawLine) => {
			const line = rawLine.trim()
			if (!line || metaTag.test(line)) {
				return
			}

			const times = []
			let match
			timeTag.lastIndex = 0
			while ((match = timeTag.exec(line)) !== null) {
				const minute = Number(match[1])
				const second = Number(match[2])
				const fraction = match[3] ? Number('0.' + match[3]) : 0
				times.push(minute * 60 + second + fraction)
			}

			const content = line.replace(timeTag, '').trim()
			if (times.length && content) {
				times.forEach((time) => {
					timedLines.push({ time, text: content })
				})
			} else if (!times.length && content) {
				// 没有时间标签时作为纯文本歌词展示，不参与高亮
				plainLines.push({ time: -1, text: content })
			}
		})

		if (timedLines.length) {
			return timedLines.sort((a, b) => a.time - b.time)
		}
		return plainLines
	}

	function handleLineClick(line) {
		if (line.time >= 0) {
			emit('seek', line.time)
		}
	}

	function measureHeight() {
		if (!instance) {
			return
		}
		nextTick(() => {
			uni.createSelectorQuery()
				.in(instance)
				.select('.lrc-player')
				.boundingClientRect((rect) => {
					if (rect && rect.height > 0) {
						measuredHeightPx.value = rect.height
					}
				})
				.exec()
		})
	}

	onMounted(() => {
		measureHeight()
		// 页面高度由父级布局/变量决定，延迟再测量一次
		setTimeout(measureHeight, 100)
	})

	watch(() => props.height, measureHeight)
	watch(() => props.lrc, measureHeight)
</script>

<style scoped>
	.lrc-player {
		/* --lrc-bg: var(--app-bg, #f7f8fa); */
		position: relative;
		width: 100%;
		overflow: hidden;
	}

	.lrc-scroll {
		width: 100%;
		height: 100%;
	}

	.lrc-line {
		display: flex;
		align-items: center;
		justify-content: center;
		height: 40px;
		padding: 0 16px;
		box-sizing: border-box;
	}

	.lrc-text {
		max-width: 100%;
		overflow: hidden;
		font-size: 14px;
		color: var(--app-sub-text-color, #808080);
		white-space: nowrap;
		text-overflow: ellipsis;
		opacity: 0.65;
		transition: color 0.3s ease, font-size 0.3s ease, opacity 0.3s ease;
	}

	.lrc-line.is-passed .lrc-text {
		opacity: 0.35;
	}

	.lrc-line.is-active .lrc-text {
		font-size: 17px;
		font-weight: 700;
		color: var(--nut-primary-color, #fa2c19);
		opacity: 1;
	}

	.lrc-empty {
		display: flex;
		align-items: center;
		justify-content: center;
		height: 100%;
		font-size: 14px;
		color: var(--app-sub-text-color, #808080);
	}

	.lrc-mask {
		position: absolute;
		right: 0;
		left: 0;
		z-index: 2;
		height: 48px;
		pointer-events: none;
	}

	.lrc-mask--top {
		top: 0;
		background: linear-gradient(to bottom, var(--lrc-bg), transparent);
	}

	.lrc-mask--bottom {
		bottom: 0;
		background: linear-gradient(to top, var(--lrc-bg), transparent);
	}
</style>
