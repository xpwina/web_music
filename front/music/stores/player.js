import { defineStore } from 'pinia'
import { computed, shallowRef } from 'vue'
import { BASE_URL } from '@/api/api'
import { collectMySong, getSongDetail, recordSongPlay, uncollectMySong } from '@/api/music'
import { useAuthStore } from './auth'

/**
 * 全局播放器状态：
 * - currentSong：当前歌曲详情
 * - audioContext：全局唯一的音频播放器对象
 */
export const usePlayerStore = defineStore('player', () => {
	// 当前歌曲信息
	const currentSong = shallowRef(null)
	// 播放器对象（shallowRef 避免被 Vue 代理）
	const audioContext = shallowRef(null)

	const playing = shallowRef(false)
	const currentTime = shallowRef(0)
	const duration = shallowRef(0)

	// 当前播放歌单列表
	const playlist = shallowRef([])
	// 播放模式：0 播放1遍后停止 1 单曲循环 2 随机播放 3 全部循环
	const playMode = shallowRef(3)

	// 已上报过播放量的歌曲 id，避免暂停后继续播放重复计数
	let recordedSongId = null

	// 完整播放地址
	const playSrc = computed(() => {
		const playUrl = currentSong.value && currentSong.value.playUrl
		if (!playUrl) {
			return ''
		}
		return /^https?:\/\//.test(playUrl) ? playUrl : BASE_URL + playUrl
	})

	function ensureAudioContext() {
		if (audioContext.value) {
			return audioContext.value
		}
		const ctx = uni.createInnerAudioContext()
		ctx.onPlay(() => {
			playing.value = true
			const song = currentSong.value
			if (song && song.id && recordedSongId !== song.id) {
				recordedSongId = song.id
				const authStore = useAuthStore()
				recordSongPlay(song.id, authStore.token).then(() => {
					if (currentSong.value && currentSong.value.id === song.id) {
						currentSong.value = {
							...currentSong.value,
							playCount: (currentSong.value.playCount || 0) + 1
						}
					}
				}).catch(() => {
					if (recordedSongId === song.id) {
						recordedSongId = null
					}
				})
			}
		})
		ctx.onPause(() => {
			playing.value = false
		})
		ctx.onStop(() => {
			playing.value = false
			currentTime.value = 0
			recordedSongId = null
		})
		ctx.onEnded(() => {
			playing.value = false
			currentTime.value = 0
			recordedSongId = null
			handleEnded()
		})
		ctx.onTimeUpdate(() => {
			currentTime.value = ctx.currentTime || 0
			duration.value = ctx.duration || 0
		})
		ctx.onError((err) => {
			console.error('音频播放失败', err)
			playing.value = false
		})
		audioContext.value = ctx
		return ctx
	}

	function setCurrentSong(song) {
		currentSong.value = song || null
	}

	/**
	 * 获取当前歌曲的歌词文本
	 * @returns {string} 没有歌词时返回空字符串
	 */
	function getCurrentLyrics() {
		if (!currentSong.value || !currentSong.value.lyrics) {
			return ''
		}
		return currentSong.value.lyrics
	}

	// 解析后的歌词缓存，避免播放进度更新时重复解析
	let parsedLyrics = { source: null, lines: [] }

	function parseTimedLyrics(text) {
		const lines = []
		const timeTag = /\[(\d{1,2}):(\d{1,2})(?:[.:](\d{1,3}))?\]/g
		text.split(/\r?\n/).forEach(rawLine => {
			const line = rawLine.trim()
			if (!line) {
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
				times.forEach(time => lines.push({ time, text: content }))
			}
		})
		return lines.sort((a, b) => a.time - b.time)
	}

	/**
	 * 获取当前播放时间对应的歌词
	 * @returns {string} 当前时间没有匹配歌词时返回空字符串
	 */
	function getCurrentLyric() {
		const text = getCurrentLyrics()
		if (!text) {
			return ''
		}
		if (parsedLyrics.source !== text) {
			parsedLyrics = { source: text, lines: parseTimedLyrics(text) }
		}
		const time = Number(currentTime.value) || 0
		let lyric = ''
		for (let i = 0; i < parsedLyrics.lines.length; i++) {
			if (parsedLyrics.lines[i].time <= time) {
				lyric = parsedLyrics.lines[i].text
			} else {
				break
			}
		}
		return lyric
	}

	/**
	 * 设置当前播放歌单列表
	 */
	function setPlaylist(songs) {
		playlist.value = Array.isArray(songs) ? songs.slice() : []
	}

	/**
	 * 收藏歌曲，默认为当前播放歌曲
	 * @param {object|number} target 歌曲对象或歌曲 id，不传时收藏当前歌曲
	 * @returns {Promise<void>}
	 */
	async function collectSong(target) {
		const song = target && typeof target === 'object' ? target : currentSong.value
		const songId = typeof target === 'number' ? target : song && song.id
		if (!songId) {
			throw new Error('没有可收藏的歌曲')
		}
		const authStore = useAuthStore()
		if (!authStore.token) {
			throw new Error('请先登录')
		}
		await collectMySong(songId, authStore.token)
		markSongCollected(songId)
	}

	// 收藏成功后同步当前歌曲与歌单列表中的收藏状态
	function markSongCollected(songId) {
		if (currentSong.value && currentSong.value.id === songId && !currentSong.value.isCollected) {
			currentSong.value = {
				...currentSong.value,
				isCollected: true,
				collectCount: (Number(currentSong.value.collectCount) || 0) + 1
			}
		}
		playlist.value = playlist.value.map(item => {
			if (!item || item.id !== songId || item.isCollected) {
				return item
			}
			return {
				...item,
				isCollected: true,
				collectCount: (Number(item.collectCount) || 0) + 1
			}
		})
	}

	/**
	 * 取消收藏歌曲，默认为当前播放歌曲
	 * @param {object|number} target 歌曲对象或歌曲 id，不传时取消当前歌曲
	 * @returns {Promise<void>}
	 */
	async function uncollectSong(target) {
		const song = target && typeof target === 'object' ? target : currentSong.value
		const songId = typeof target === 'number' ? target : song && song.id
		if (!songId) {
			throw new Error('没有可取消收藏的歌曲')
		}
		const authStore = useAuthStore()
		if (!authStore.token) {
			throw new Error('请先登录')
		}
		await uncollectMySong(songId, authStore.token)
		markSongUncollected(songId)
	}

	// 取消收藏成功后同步当前歌曲与歌单列表中的收藏状态
	function markSongUncollected(songId) {
		if (currentSong.value && currentSong.value.id === songId && currentSong.value.isCollected) {
			currentSong.value = {
				...currentSong.value,
				isCollected: false,
				collectCount: Math.max((Number(currentSong.value.collectCount) || 0) - 1, 0)
			}
		}
		playlist.value = playlist.value.map(item => {
			if (!item || item.id !== songId || !item.isCollected) {
				return item
			}
			return {
				...item,
				isCollected: false,
				collectCount: Math.max((Number(item.collectCount) || 0) - 1, 0)
			}
		})
	}

	/**
	 * 获取歌曲收藏状态，默认为当前播放歌曲
	 * @param {object|number} target 歌曲对象或歌曲 id，不传时查询当前歌曲
	 * @returns {Promise<boolean>} 是否已收藏
	 */
	async function getSongCollectStatus(target) {
		const song = target && typeof target === 'object' ? target : currentSong.value
		const songId = typeof target === 'number' ? target : song && song.id
		if (!songId) {
			return false
		}
		const authStore = useAuthStore()
		const detail = await getSongDetail(songId, authStore.token)
		const collected = !!(detail && detail.isCollected)
		syncSongCollectState(songId, collected, detail && detail.collectCount)
		return collected
	}

	// 用服务端返回的收藏状态与收藏数同步当前歌曲和歌单列表
	function syncSongCollectState(songId, collected, collectCount) {
		const count = Number(collectCount)
		const apply = item => {
			if (!item || item.id !== songId) {
				return item
			}
			return {
				...item,
				isCollected: collected,
				collectCount: Number.isFinite(count) && count >= 0 ? count : item.collectCount
			}
		}
		currentSong.value = apply(currentSong.value)
		playlist.value = playlist.value.map(apply)
	}

	/**
	 * 从歌单列表中移除歌曲
	 * @param {number} songId 歌曲 id
	 * @returns {number} 实际移除的数量
	 */
	function removeFromPlaylist(songId) {
		if (songId == null) {
			return 0
		}
		const before = playlist.value.length
		playlist.value = playlist.value.filter(item => item.id !== songId)
		return before - playlist.value.length
	}

	/**
	 * 设置播放模式
	 * @param {number} mode 0 播放1遍后停止 1 单曲循环 2 随机播放 3 全部循环
	 */
	function setPlayMode(mode) {
		const value = Number(mode)
		if (Number.isInteger(value) && value >= 0 && value <= 3) {
			playMode.value = value
		}
	}

	/**
	 * 当前歌曲播放结束后的处理
	 * 0 播放1遍后停止；1 单曲循环；2 随机播放；3 顺序循环
	 */
	function handleEnded() {
		const mode = playMode.value
		if (mode === 0) {
			return
		}
		if (mode === 1) {
			if (currentSong.value) {
				play(currentSong.value)
			}
			return
		}

		const list = playlist.value
		if (!list.length) {
			return
		}

		if (mode === 2) {
			const next = randomSong()
			if (next) {
				play(next)
			}
			return
		}

		// 3 顺序循环：播完最后一首回到第一首
		const currentId = currentSong.value && currentSong.value.id
		const currentIndex = list.findIndex(item => item.id === currentId)
		const nextIndex = currentIndex < 0 ? 0 : (currentIndex + 1) % list.length
		play(list[nextIndex])
	}

	/**
	 * 随机取歌单中的一首歌，歌单大于 1 首时避免取到当前歌曲
	 */
	function randomSong() {
		const list = playlist.value
		if (!list.length) {
			return null
		}
		const currentId = currentSong.value && currentSong.value.id
		const candidates = list.filter(item => !currentId || item.id !== currentId)
		const pool = candidates.length ? candidates : list
		return pool[Math.floor(Math.random() * pool.length)] || null
	}

	/**
	 * 下一曲：随机模式随机播放，其他模式按顺序播放，最后一首之后回到第一首
	 */
	function next() {
		const list = playlist.value
		if (!list.length) {
			return
		}
		if (playMode.value === 2) {
			const song = randomSong()
			if (song) {
				play(song)
			}
			return
		}
		const currentId = currentSong.value && currentSong.value.id
		const currentIndex = list.findIndex(item => item.id === currentId)
		const nextIndex = currentIndex < 0 ? 0 : (currentIndex + 1) % list.length
		play(list[nextIndex])
	}

	/**
	 * 上一曲：随机模式随机播放，其他模式按顺序播放，第一首之前回到最后一首
	 */
	function prev() {
		const list = playlist.value
		if (!list.length) {
			return
		}
		if (playMode.value === 2) {
			const song = randomSong()
			if (song) {
				play(song)
			}
			return
		}
		const currentId = currentSong.value && currentSong.value.id
		const currentIndex = list.findIndex(item => item.id === currentId)
		const prevIndex = currentIndex <= 0 ? list.length - 1 : currentIndex - 1
		play(list[prevIndex])
	}

	/**
	 * 播放歌曲；传入歌曲信息时会同时更新 currentSong
	 */
	function play(song) {
		if (song) {
			setCurrentSong(song)
		}
		if (!playSrc.value) {
			return
		}
		const ctx = ensureAudioContext()
		if (ctx.src !== playSrc.value) {
			ctx.src = playSrc.value
		}
		ctx.play()
	}

	function pause() {
		if (audioContext.value) {
			audioContext.value.pause()
		}
	}

	function stop() {
		if (audioContext.value) {
			audioContext.value.stop()
		}
	}

	function toggle() {
		if (playing.value) {
			pause()
		} else {
			play()
		}
	}

	function seek(time) {
		if (!audioContext.value) {
			return
		}
		audioContext.value.seek(Number(time) || 0)
	}

	function destroy() {
		if (audioContext.value) {
			audioContext.value.stop()
			audioContext.value.destroy()
			audioContext.value = null
		}
		playing.value = false
		currentTime.value = 0
		duration.value = 0
		recordedSongId = null
	}

	return {
		currentSong,
		playlist,
		playMode,
		audioContext,
		playing,
		currentTime,
		duration,
		playSrc,
		setCurrentSong,
		getCurrentLyrics,
		getCurrentLyric,
		setPlaylist,
		removeFromPlaylist,
		collectSong,
		uncollectSong,
		getSongCollectStatus,
		setPlayMode,
		play,
		next,
		prev,
		pause,
		stop,
		toggle,
		seek,
		destroy
	}
}, {
	// 持久化当前歌曲、播放队列和播放模式，刷新页面后可恢复
	unistorage: {
		key: 'music-player',
		paths: ['currentSong', 'playlist', 'playMode', 'duration']
	}
})
