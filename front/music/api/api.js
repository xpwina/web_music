// 默认服务器地址，实际以 static/server-config.json 中的配置为准
const DEFAULT_BASE_URL = 'http://192.168.15.146:8080'
const SERVER_CONFIG_URL = 'static/server-config.json'

function resolveBaseUrl() {
	if (typeof window === 'undefined' || typeof XMLHttpRequest === 'undefined') {
		return DEFAULT_BASE_URL
	}
	try {
		const xhr = new XMLHttpRequest()
		xhr.open('GET', SERVER_CONFIG_URL + '?t=' + Date.now(), false)
		xhr.send(null)
		if (xhr.status >= 200 && xhr.status < 300 && xhr.responseText) {
			const config = JSON.parse(xhr.responseText)
			if (config && typeof config.baseUrl === 'string' && config.baseUrl.trim()) {
				return config.baseUrl.trim().replace(/\/+$/, '')
			}
		}
	} catch (e) {
		// 读取配置失败时使用默认地址
	}
	return DEFAULT_BASE_URL
}

export const BASE_URL = resolveBaseUrl()

export const api = {
	// 登录
	loginUrl: '/api/auth/login',
	// 注册
	registerUrl: '/api/auth/register',
	// 系统详情
	systemInfoUrl: '/api/settings',
	// 轮播图列表
	bannerListUrl: '/api/banners',
	// 热搜列表
	hotSearchesUrl: '/api/hot-searches',
	// 新歌推荐
	newSongsUrl: '/api/songs/new',
	// 最多播放
	mostPlayedSongsUrl: '/api/songs/most-played',
	// 最多收藏
	mostCollectedSongsUrl: '/api/songs/most-collected',
	// 热门歌单
	hotSongListsUrl: '/api/song-lists/hot',
	// 推荐歌单
	preferSongListsUrl: '/api/song-lists/prefer',
	// 歌单歌曲（后接 /歌单id/songs）
	songListSongsUrl: '/api/song-lists',
	// 随机歌曲（同一 seed 翻页不重复）
	randomSongsUrl: '/api/songs/random',
	// 随机歌单（同一 seed 翻页不重复）
	randomSongListsUrl: '/api/song-lists/random',
	// 搜索歌曲、歌手
	songSearchUrl: '/api/songs/search',
	// 歌曲详情（后接 /歌曲id）
	songDetailUrl: '/api/songs',
	// 记录播放量（POST，后接 /歌曲id/play）
	recordSongPlayUrl: '/api/songs',
	// 歌曲分类
	songTypesUrl: '/api/song-types',
	// 按分类查询歌曲（后接 /分类id）
	songsByTypeUrl: '/api/songs/type',
	// 我收藏的音乐
	myCollectedSongsUrl: '/api/user/music/collects',
	// 我收藏的音乐数量
	myCollectedSongsCountUrl: '/api/user/music/collects/count',
	// 收藏歌曲（后接 /歌曲id/collect）
	mySongCollectUrl: '/api/user/music',
	// 批量收藏歌曲
	batchCollectSongsUrl: '/api/user/music/batch/collect',
	// 批量取消收藏歌曲
	batchUncollectSongsUrl: '/api/user/music/batch/uncollect',
	// 我的歌单列表 / 新增歌单（私有）
	mySongListsUrl: '/api/user/song-lists',
	// 收藏歌单 / 取消收藏歌单（后接 /歌单id/collect）
	mySongListCollectUrl: '/api/user/song-lists',
	// 我收藏的歌单（分页）
	myCollectedSongListsUrl: '/api/user/song-lists/collects',
	// 向自己的歌单追加歌曲（后接 /歌单id/songs）
	mySongListSongsUrl: '/api/user/song-lists',
	// 歌单封面上传
	mySongListCoverUploadUrl: '/api/user/song-lists/cover',
	// 用户主页详情 / 创建的歌单 / 收藏的歌单（后接 /用户id）
	userDetailUrl: '/api/users',
	// 我的用户详情（当前登录用户，无需传 id）
	myProfileUrl: '/api/user/profile',
	// 上传我的头像
	myProfileAvatarUploadUrl: '/api/user/profile/avatar',
	// 关注 / 取消关注用户（后接 /用户id）
	userFollowUrl: '/api/user/follows',
	// 我关注的用户列表
	myFollowingUsersUrl: '/api/user/follows/users',
	// 我的粉丝列表
	myFollowerUsersUrl: '/api/user/follows/followers',
	// 我的消息（分页）
	myMessagesUrl: '/api/user/messages',
	// 我的未读消息数
	myMessagesUnreadCountUrl: '/api/user/messages/unread-count',
	// 帮助内容
	helpListUrl: '/api/help',
	// 关于页面内容
	aboutContentUrl: '/api/about',
	// 提交用户反馈
	feedbackUrl: '/api/user/feedback',
	// 新歌推荐（分页）
	newSongsPageUrl: '/api/songs/new/page',
	// 最多播放（分页）
	mostPlayedSongsPageUrl: '/api/songs/most-played/page',
	// 最多收藏（分页）
	mostCollectedSongsPageUrl: '/api/songs/most-collected/page',
	// 热门歌单（分页）
	hotSongListsPageUrl: '/api/song-lists/hot/page',
	// 推荐歌单（分页）
	preferSongListsPageUrl: '/api/song-lists/prefer/page',
	// 我收藏的音乐（分页）
	myCollectedSongsPageUrl: '/api/user/music/collects/page',
	// 最近播放（分页）
	myRecentSongsPageUrl: '/api/user/music/recent/page'
}

// request({
// 	url: api.bannerListUrl,
// 	method: 'GET'
// })
