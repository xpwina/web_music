import { defineStore } from 'pinia'
import { request } from '@/utils/request'
import { BASE_URL, api } from '@/api/api'

const DEFAULT_SITE_NAME = '音乐播放器'

export const useSiteStore = defineStore('site', {
	state: () => ({
		siteName: DEFAULT_SITE_NAME,
		siteLogo: '',
		icpNumber: '',
		icpLink: '',
		loaded: false,
		loading: false
	}),

	getters: {
		logoUrl: state => {
			if (!state.siteLogo) {
				return ''
			}
			if (/^https?:\/\//i.test(state.siteLogo)) {
				return state.siteLogo
			}
			return BASE_URL + state.siteLogo
		}
	},

	actions: {
		async fetchSettings(force = false) {
			if (this.loading) {
				return
			}
			if (this.loaded && !force) {
				return
			}

			this.loading = true
			try {
				const data = await request({
					url: api.systemInfoUrl,
					method: 'GET'
				})
				if (data) {
					this.siteName = data.siteName || DEFAULT_SITE_NAME
					this.siteLogo = data.siteLogo || ''
					this.icpNumber = data.icpNumber || ''
					this.icpLink = data.icpLink || ''
				}
				this.loaded = true
			} catch (error) {
				// 启动时静默失败，保留默认值；下次调用可重试
				console.warn('[site] 获取系统配置失败:', error && error.message)
			} finally {
				this.loading = false
			}
		}
	}
})
