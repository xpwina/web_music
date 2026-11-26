import { defineStore } from 'pinia'
import { getPublicSiteSettings } from '@/api/system'

const DEFAULT_SITE_NAME = '音乐播放器'

interface SiteState {
  siteName: string
  siteLogo: string
  loaded: boolean
  loading: boolean
}

export const useSiteStore = defineStore('site', {
  state: (): SiteState => {
    return {
      siteName: DEFAULT_SITE_NAME,
      siteLogo: '',
      loaded: false,
      loading: false
    }
  },
  getters: {
    displayName(state): string {
      return state.siteName || DEFAULT_SITE_NAME
    }
  },
  actions: {
    async fetchSettings(force = false) {
      if (this.loading) return
      if (this.loaded && !force) return

      this.loading = true
      try {
        const res = await getPublicSiteSettings()
        this.siteName = res.data.siteName || DEFAULT_SITE_NAME
        this.siteLogo = res.data.siteLogo || ''
        this.loaded = true
      } catch {
        // 请求失败时保留默认名称与图标
      } finally {
        this.loading = false
      }
    }
  }
})
