import { defineStore } from 'pinia'
import { request } from '@/utils/request'
import { api } from '../api/api'

export const useAuthStore = defineStore('auth', {
	state: () => ({
		token: '',
		tokenType: 'Bearer',
		expiresIn: 0,
		userId: 0,
		username: '',
		nickname: '',
		role: ''
	}),

	getters: {
		isLoggedIn: state => !!state.token
	},

	actions: {
		async login(payload) {
			const data = await request({
				url: api.loginUrl,
				method: 'POST',
				data: payload
			})
			this.setAuth(data)
			return data
		},

		async register(payload) {
			const data = await request({
				url: api.registerUrl,
				method: 'POST',
				data: payload
			})
			this.setAuth(data)
			return data
		},

		setAuth(data) {
			this.token = data.token || ''
			this.tokenType = data.tokenType || 'Bearer'
			this.expiresIn = data.expiresIn || 0
			this.userId = data.userId || 0
			this.username = data.username || ''
			this.nickname = data.nickname || ''
			this.role = data.role || ''
		},

		async fetchMe() {
			if (!this.token) {
				return null
			}
			return request({
				url: '/api/auth/me',
				method: 'GET',
				token: this.token
			})
		},

		logout() {
			this.token = ''
			this.tokenType = 'Bearer'
			this.expiresIn = 0
			this.userId = 0
			this.username = ''
			this.nickname = ''
			this.role = ''
		}
	},

	unistorage: {
		key: 'music-auth',
		paths: ['token', 'tokenType', 'expiresIn', 'userId', 'username', 'nickname', 'role']
	}
})
