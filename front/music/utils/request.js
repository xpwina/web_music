import { BASE_URL } from "../api/api"

// const BASE_URL = 'http://localhost:8080'

export function request(options) {
	const { url, method = 'GET', data, token } = options

	return new Promise((resolve, reject) => {
		const header = {
			'Content-Type': 'application/json'
		}
		if (token) {
			header.Authorization = 'Bearer ' + token
		}

		uni.request({
			url: BASE_URL + url,
			method,
			data,
			header,
			success: (res) => {
				const body = res.data
				if (res.statusCode >= 200 && res.statusCode < 300) {
					if (body && typeof body === 'object' && 'code' in body) {
						if (body.code === 200) {
							resolve(body.data)
						} else {
							reject(new Error(body.message || '请求失败'))
						}
					} else {
						resolve(body)
					}
				} else {
					reject(new Error((body && body.message) || `请求失败（${res.statusCode}）`))
				}
			},
			fail: (err) => {
				reject(new Error(err && err.errMsg ? err.errMsg : '网络异常'))
			}
		})
	})
}
