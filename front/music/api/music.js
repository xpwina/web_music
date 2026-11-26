import { request } from '@/utils/request'
import { BASE_URL, api } from './api'

// #ifdef H5
// H5 下 canvasToTempFilePath 返回的是 data:/blob: 地址，uni.uploadFile 无法直接上传，
// 需要先转成 Blob 再以 multipart 方式提交。
async function uploadImageH5(url, filePath, token) {
	const sourceResponse = await fetch(filePath)
	const blob = await sourceResponse.blob()
	const formData = new FormData()
	const extension = blob.type === 'image/png' ? 'png' : 'jpg'
	formData.append('file', blob, 'upload.' + extension)

	const uploadResponse = await fetch(url, {
		method: 'POST',
		headers: token ? { Authorization: 'Bearer ' + token } : {},
		body: formData
	})
	let body = null
	try {
		body = await uploadResponse.json()
	} catch (e) {
		body = null
	}
	if (uploadResponse.ok && body && body.code === 200) {
		return body.data
	}
	throw new Error((body && body.message) || '上传失败')
}
// #endif

function uploadImage(uploadPath, filePath, token) {
	const url = BASE_URL + uploadPath

	// #ifdef H5
	return uploadImageH5(url, filePath, token)
	// #endif

	// #ifndef H5
	return new Promise((resolve, reject) => {
		uni.uploadFile({
			url,
			filePath,
			name: 'file',
			header: token ? { Authorization: 'Bearer ' + token } : {},
			success: (res) => {
				let body = res.data
				try {
					body = typeof body === 'string' ? JSON.parse(body) : body
				} catch (e) {
					body = null
				}
				if (res.statusCode >= 200 && res.statusCode < 300 && body && body.code === 200) {
					resolve(body.data)
				} else {
					reject(new Error((body && body.message) || '上传失败'))
				}
			},
			fail: (err) => {
				reject(new Error(err && err.errMsg ? err.errMsg : '网络异常'))
			}
		})
	})
	// #endif
}

export function getNewSongs(limit = 12) {
	return request({
		url: api.newSongsUrl,
		method: 'GET',
		data: { limit }
	})
}

export function getMostPlayedSongs(limit = 12) {
	return request({
		url: api.mostPlayedSongsUrl,
		method: 'GET',
		data: { limit }
	})
}

export function getMostCollectedSongs(limit = 12) {
	return request({
		url: api.mostCollectedSongsUrl,
		method: 'GET',
		data: { limit }
	})
}

export function getHotSongLists(limit = 12) {
	return request({
		url: api.hotSongListsUrl,
		method: 'GET',
		data: { limit }
	})
}

export function getPreferSongLists(limit = 12) {
	return request({
		url: api.preferSongListsUrl,
		method: 'GET',
		data: { limit }
	})
}

export function getSongListSongs(songListId, { page = 1, size = 10 } = {}, token) {
	return request({
		url: `${api.songListSongsUrl}/${songListId}/songs`,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getRandomSongs({ page = 1, size = 10, seed } = {}) {
	return request({
		url: api.randomSongsUrl,
		method: 'GET',
		data: { page, size, seed }
	})
}

export function getRandomSongLists({ page = 1, size = 10, seed } = {}) {
	return request({
		url: api.randomSongListsUrl,
		method: 'GET',
		data: { page, size, seed }
	})
}

export function getMySongLists({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.mySongListsUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getMyCollectedSongLists({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myCollectedSongListsUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function createMySongList(data, token) {
	return request({
		url: api.mySongListsUrl,
		method: 'POST',
		data,
		token
	})
}

export function addSongsToMySongList(songListId, songIds, token) {
	return request({
		url: `${api.mySongListSongsUrl}/${songListId}/songs`,
		method: 'POST',
		data: { songIds },
		token
	})
}

export function updateMySongList(songListId, data, token) {
	return request({
		url: `${api.mySongListsUrl}/${songListId}`,
		method: 'PUT',
		data,
		token
	})
}

export function deleteMySongList(songListId, token) {
	return request({
		url: `${api.mySongListsUrl}/${songListId}`,
		method: 'DELETE',
		token
	})
}

export function removeSongsFromMySongList(songListId, songIds, token) {
	return request({
		url: `${api.mySongListSongsUrl}/${songListId}/songs/batch/delete`,
		method: 'POST',
		data: { songIds },
		token
	})
}

export function uploadSongListCover(filePath, token) {
	return uploadImage(api.mySongListCoverUploadUrl, filePath, token)
}

export function getUserDetail(userId, token) {
	return request({
		url: `${api.userDetailUrl}/${userId}`,
		method: 'GET',
		token
	})
}

export function getMyProfile(token) {
	return request({
		url: api.myProfileUrl,
		method: 'GET',
		token
	})
}

export function updateMyProfile(data, token) {
	return request({
		url: api.myProfileUrl,
		method: 'PUT',
		data,
		token
	})
}

export function uploadUserAvatar(filePath, token) {
	return uploadImage(api.myProfileAvatarUploadUrl, filePath, token)
}

export function getUserSongLists(userId, { page = 1, size = 10 } = {}) {
	return request({
		url: `${api.userDetailUrl}/${userId}/song-lists`,
		method: 'GET',
		data: { page, size }
	})
}

export function getUserCollectedSongLists(userId, { page = 1, size = 10 } = {}) {
	return request({
		url: `${api.userDetailUrl}/${userId}/collected-song-lists`,
		method: 'GET',
		data: { page, size }
	})
}

export function followUser(userId, token) {
	return request({
		url: `${api.userFollowUrl}/${userId}`,
		method: 'POST',
		token
	})
}

export function unfollowUser(userId, token) {
	return request({
		url: `${api.userFollowUrl}/${userId}`,
		method: 'DELETE',
		token
	})
}

export function getMyFollowingUsers({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myFollowingUsersUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getMyFollowerUsers({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myFollowerUsersUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getMyMessages({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myMessagesUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getMyUnreadMessageCount(token) {
	return request({
		url: api.myMessagesUnreadCountUrl,
		method: 'GET',
		token
	})
}

export function markMessageRead(messageId, token) {
	return request({
		url: `${api.myMessagesUrl}/${messageId}/read`,
		method: 'POST',
		token
	})
}

export function markAllMessagesRead(token) {
	return request({
		url: `${api.myMessagesUrl}/read-all`,
		method: 'POST',
		token
	})
}

export function getHelpList() {
	return request({
		url: api.helpListUrl,
		method: 'GET'
	})
}

export function submitFeedback(data, token) {
	return request({
		url: api.feedbackUrl,
		method: 'POST',
		data,
		token
	})
}

export function getAboutContent() {
	return request({
		url: api.aboutContentUrl,
		method: 'GET'
	})
}

export function collectMySongList(songListId, token) {
	return request({
		url: `${api.mySongListCollectUrl}/${songListId}/collect`,
		method: 'POST',
		token
	})
}

export function uncollectMySongList(songListId, token) {
	return request({
		url: `${api.mySongListCollectUrl}/${songListId}/collect`,
		method: 'DELETE',
		token
	})
}

export function collectMySong(songId, token) {
	return request({
		url: `${api.mySongCollectUrl}/${songId}/collect`,
		method: 'POST',
		token
	})
}

export function batchCollectMySongs(songIds, token) {
	return request({
		url: api.batchCollectSongsUrl,
		method: 'POST',
		data: { songIds },
		token
	})
}

export function uncollectMySong(songId, token) {
	return request({
		url: `${api.mySongCollectUrl}/${songId}/collect`,
		method: 'DELETE',
		token
	})
}

export function batchUncollectMySongs(songIds, token) {
	return request({
		url: api.batchUncollectSongsUrl,
		method: 'POST',
		data: { songIds },
		token
	})
}

export function getHotSearches() {
	return request({
		url: api.hotSearchesUrl,
		method: 'GET'
	})
}

export function searchSongs(keyword, { page = 1, size = 10 } = {}) {
	return request({
		url: api.songSearchUrl,
		method: 'GET',
		data: { keyword, page, size }
	})
}

export function getSongDetail(songId, token) {
	return request({
		url: `${api.songDetailUrl}/${songId}`,
		method: 'GET',
		token
	})
}

export function recordSongPlay(songId, token) {
	return request({
		url: `${api.recordSongPlayUrl}/${songId}/play`,
		method: 'POST',
		token
	})
}

export function getSongTypes() {
	return request({
		url: api.songTypesUrl,
		method: 'GET'
	})
}

export function getSongsByType(typeId, { page = 1, size = 20 } = {}) {
	return request({
		url: `${api.songsByTypeUrl}/${typeId}`,
		method: 'GET',
		data: { page, size }
	})
}

export function getMyCollectedSongs(params = {}, token) {
	return request({
		url: api.myCollectedSongsUrl,
		method: 'GET',
		data: {
			current: 1,
			size: 20,
			...params
		},
		token
	})
}

export function getMyCollectedSongsCount(token) {
	return request({
		url: api.myCollectedSongsCountUrl,
		method: 'GET',
		token
	})
}

export function getNewSongsPage({ page = 1, size = 10 } = {}) {
	return request({
		url: api.newSongsPageUrl,
		method: 'GET',
		data: { page, size }
	})
}

export function getMostPlayedSongsPage({ page = 1, size = 10 } = {}) {
	return request({
		url: api.mostPlayedSongsPageUrl,
		method: 'GET',
		data: { page, size }
	})
}

export function getMostCollectedSongsPage({ page = 1, size = 10 } = {}) {
	return request({
		url: api.mostCollectedSongsPageUrl,
		method: 'GET',
		data: { page, size }
	})
}

export function getHotSongListsPage({ page = 1, size = 10 } = {}) {
	return request({
		url: api.hotSongListsPageUrl,
		method: 'GET',
		data: { page, size }
	})
}

export function getPreferSongListsPage({ page = 1, size = 10 } = {}) {
	return request({
		url: api.preferSongListsPageUrl,
		method: 'GET',
		data: { page, size }
	})
}

export function getMyCollectedSongsPage({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myCollectedSongsPageUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}

export function getMyRecentSongsPage({ page = 1, size = 10 } = {}, token) {
	return request({
		url: api.myRecentSongsPageUrl,
		method: 'GET',
		data: { page, size },
		token
	})
}
