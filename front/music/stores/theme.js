import { defineStore } from 'pinia'

export const PRIMARY_COLORS = [
	{ name: 'QQ绿', value: '#31c27c' },
	{ name: '京东红', value: '#fa2c19' },
	{ name: '天空蓝', value: '#1677ff' },
	{ name: '薄荷绿', value: '#00b578' },
	{ name: '薰衣草紫', value: '#7c5cff' },
	{ name: '日落橙', value: '#fa6419' }
]

const PALETTES = {
	light: {
		background: '#f7f8fa',
		card: '#ffffff',
		text: '#1a1a1a',
		subText: '#808080',
		border: '#ebedf0'
	},
	dark: {
		background: '#131313',
		card: '#1b1b1b',
		text: '#f5f5f5',
		subText: '#a0a0a0',
		border: '#2b2b2b'
	}
}

export const useThemeStore = defineStore('theme', {
	state: () => ({
		mode: 'light',
		primaryColor: PRIMARY_COLORS[0].value
	}),

	getters: {
		isDark: state => state.mode === 'dark',
		palette() {
			return PALETTES[this.mode] || PALETTES.light
		},
		themeVars() {
			return {
				'--app-bg': this.palette.background,
				'--app-card-bg': this.palette.card,
				'--app-text-color': this.palette.text,
				'--app-sub-text-color': this.palette.subText,
				'--app-border-color': this.palette.border,
				'--nut-primary-color': this.primaryColor,
				'--nut-primary-color-end': this.primaryColor,
				'--nut-button-primary-background-color': this.primaryColor,
				'--nut-button-primary-border-color': this.primaryColor
			}
		}
	},

	actions: {
		setMode(mode) {
			this.mode = mode === 'dark' ? 'dark' : 'light'
			this.applySystemTheme()
		},
		toggleMode() {
			this.setMode(this.isDark ? 'light' : 'dark')
		},
		setPrimaryColor(color) {
			this.primaryColor = color
			this.applySystemTheme()
		},
		reset() {
			this.mode = 'light'
			this.primaryColor = PRIMARY_COLORS[0].value
			this.applySystemTheme()
		},
		applySystemTheme() {
			uni.setNavigationBarColor({
				frontColor: this.isDark ? '#ffffff' : '#000000',
				backgroundColor: this.palette.background,
				fail: () => {}
			})

			// #ifdef H5
			if (typeof document !== 'undefined') {
				const root = document.documentElement
				root.classList.toggle('nut-theme-dark', this.isDark)
				Object.entries(this.themeVars).forEach(([key, value]) => {
					root.style.setProperty(key, value)
				})
			}
			// #endif
		}
	},

	unistorage: {
		key: 'music-theme',
		paths: ['mode', 'primaryColor'],
		afterRestore({ store }) {
			store.applySystemTheme()
		}
	}
})
