<template>
	<view class="cover-wrap">
		<view class="cd" :class="{ 'is-playing': playing }">
			<view class="cd-gradient"></view>
			<view class="cd-grooves"></view>
			<view class="cd-shine"></view>
			<view class="cd-glow"></view>

			<view class="cd-label">
				<image class="cd-art" :src="BASE_URL + item.photo" mode="aspectFill"></image>
				<view class="cd-hole"></view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { BASE_URL } from '../api/api';
	const props = defineProps({
		playing: {
			type: Boolean,
			default: false
		},
		item: {
			type: Object,
			default: {}
		}
	})
</script>

<style>
	.cover-wrap {
		display: flex;
		justify-content: center;
		padding: 24rpx 0;
	}

	.cd {
		position: relative;
		width: 62vw;
		height: 62vw;
		overflow: hidden;
		border-radius: 50%;
		box-shadow:
			0 24rpx 60rpx rgba(0, 0, 0, 0.28),
			0 0 0 2rpx rgba(255, 255, 255, 0.35) inset;
	}

	.cd-gradient {
		position: absolute;
		top: 0;
		right: 0;
		bottom: 0;
		left: 0;
		background: linear-gradient(135deg, #ff6a88, #a18cd1, #84fab0);
		background: conic-gradient(
			from 0deg,
			#ff6a88 0deg,
			#ff9a8b 45deg,
			#fbc2eb 90deg,
			#a6c1ee 140deg,
			#84fab0 190deg,
			#8fd3f4 240deg,
			#a18cd1 300deg,
			#ff6a88 360deg
		);
		animation: cd-spin 16s linear infinite;
		will-change: transform;
	}

	.cd-grooves {
		position: absolute;
		top: 5%;
		right: 5%;
		bottom: 5%;
		left: 5%;
		border-radius: 50%;
		background: repeating-radial-gradient(
			circle at center,
			rgba(255, 255, 255, 0.14) 0,
			rgba(255, 255, 255, 0.14) 1px,
			transparent 2px,
			transparent 7px
		);
		opacity: 0.75;
	}

	.cd-shine {
		position: absolute;
		top: 0;
		right: 0;
		bottom: 0;
		left: 0;
		border-radius: 50%;
		background: conic-gradient(
			from 0deg,
			transparent 0deg,
			rgba(255, 255, 255, 0.55) 18deg,
			transparent 55deg,
			transparent 180deg,
			rgba(255, 255, 255, 0.25) 210deg,
			transparent 240deg
		);
		animation: cd-spin 16s linear infinite;
		opacity: 0.8;
	}

	.cd-glow {
		position: absolute;
		top: 12%;
		right: 12%;
		bottom: 12%;
		left: 12%;
		border-radius: 50%;
		background: radial-gradient(
			circle at 32% 28%,
			rgba(255, 255, 255, 0.85),
			transparent 45%
		);
		opacity: 0.5;
		animation: cd-breathe 4s ease-in-out infinite;
	}

	.cd-label {
		position: absolute;
		top: 50%;
		left: 50%;
		z-index: 3;
		width: 30vw;
		height: 30vw;
		overflow: hidden;
		border: 2px solid rgba(255, 255, 255, 0.5);
		border-radius: 50%;
		background: rgba(0, 0, 0, 0.15);
		box-shadow: 0 8rpx 28rpx rgba(0, 0, 0, 0.35);
		transform: translate(-50%, -50%);
		animation: cd-label-spin 16s linear infinite;
		will-change: transform;
	}

	.cd-art {
		width: 100%;
		height: 100%;
		opacity: 0.9;
	}

	.cd-hole {
		position: absolute;
		top: 50%;
		left: 50%;
		width: 7vw;
		height: 7vw;
		border-radius: 50%;
		background: var(--app-bg, #f7f8fa);
		box-shadow:
			inset 0 2px 6px rgba(0, 0, 0, 0.4),
			0 0 0 2px rgba(255, 255, 255, 0.25);
		transform: translate(-50%, -50%);
	}

	.cd-gradient,
	.cd-shine,
	.cd-glow,
	.cd-label {
		animation-play-state: paused;
	}

	.cd.is-playing .cd-gradient,
	.cd.is-playing .cd-shine,
	.cd.is-playing .cd-glow,
	.cd.is-playing .cd-label {
		animation-play-state: running;
	}

	@keyframes cd-label-spin {
		from {
			transform: translate(-50%, -50%) rotate(0deg);
		}
		to {
			transform: translate(-50%, -50%) rotate(360deg);
		}
	}

	@keyframes cd-spin {
		from {
			transform: rotate(0deg);
		}
		to {
			transform: rotate(360deg);
		}
	}

	@keyframes cd-breathe {
		0%,
		100% {
			opacity: 0.35;
			transform: scale(0.96);
		}
		50% {
			opacity: 0.7;
			transform: scale(1.04);
		}
	}
</style>
