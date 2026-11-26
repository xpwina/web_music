import { defineStore } from 'pinia'
import { getMyProfile } from '@/api/music'
import { useAuthStore } from './auth'

// 后端 sex：0 保密 1 男 2 女；页面 gender：secret/male/female
const GENDER_BY_SEX = { 0: 'secret', 1: 'male', 2: 'female' }
const SEX_BY_GENDER = { secret: 0, male: 1, female: 2 }

// 正在进行的资料请求，避免多组件重复调用接口
let profilePromise = null

export const useUserStore = defineStore('user', {
	state: () => ({
		userId: 0,
		username: '',
		nickname: '',
		avatar: '',
		sex: 0,
		gender: 'secret',
		signature: ''
	}),

	getters: {
		isLoaded: state => state.userId > 0,
		genderLabel: state => ({ male: '男', female: '女', secret: '保密' }[state.gender] || '保密')
	},

	actions: {
		/**
		 * 从 /api/user/profile 拉取当前登录用户资料并同步到本地
		 */
		async fetchProfile() {
			const authStore = useAuthStore()
			if (!authStore.token) {
				this.reset()
				return null
			}
			if (profilePromise) {
				return profilePromise
			}
			profilePromise = getMyProfile(authStore.token).then(data => {
				this.applyProfile(data, authStore)
				return data
			}).finally(() => {
				profilePromise = null
			})
			return profilePromise
		},

		applyProfile(data, authStore) {
			if (!data) {
				return
			}
			this.userId = data.id || (authStore && authStore.userId) || 0
			this.username = (authStore && authStore.username) || this.username
			this.nickname = data.nickname || ''
			this.avatar = data.avatar || ''
			this.sex = Number(data.sex) || 0
			this.gender = GENDER_BY_SEX[this.sex] || 'secret'
			this.signature = data.signature || ''
		},

		/**
		 * 本地更新资料，同时保持 sex 与 gender 一致
		 */
		updateProfile(profile) {
			if (!profile) {
				return
			}
			this.$patch(profile)
			if (profile.gender !== undefined) {
				this.sex = SEX_BY_GENDER[profile.gender] || 0
			}
			if (profile.sex !== undefined) {
				this.gender = GENDER_BY_SEX[Number(profile.sex)] || 'secret'
			}
		},

		reset() {
			this.userId = 0
			this.username = ''
			this.nickname = ''
			this.avatar = ''
			this.sex = 0
			this.gender = 'secret'
			this.signature = ''
		}
	},

	unistorage: {
		key: 'music-user-profile',
		paths: ['userId', 'username', 'nickname', 'avatar', 'sex', 'gender', 'signature']
	}
})
