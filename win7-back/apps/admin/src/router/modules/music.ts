export const musicAdminRoutes: AppCustomRouteRecordRaw[] = [
  {
    path: '/dashboard',
    component: '#',
    redirect: '/dashboard/analysis',
    name: 'Dashboard',
    meta: {
      title: 'router.dashboard',
      icon: 'mdi:view-dashboard'
    },
    children: [
      {
        path: 'analysis',
        component: 'views/Dashboard/Analysis',
        name: 'Analysis',
        meta: {
          title: 'router.dashboard',
          icon: 'mdi:view-dashboard',
          noCache: true,
          affix: true
        }
      }
    ]
  },
  {
    path: '/music',
    component: '#',
    redirect: '/music/songs',
    name: 'Music',
    meta: {
      title: '音乐管理',
      icon: 'mdi:music'
    },
    children: [
      {
        path: 'songs',
        component: 'views/Music/Songs',
        name: 'MusicSongs',
        meta: {
          title: '歌曲管理',
          icon: 'mdi:music-note'
        }
      },
      {
        path: 'types',
        component: 'views/Music/SongTypes',
        name: 'MusicSongTypes',
        meta: {
          title: '歌曲类型',
          icon: 'mdi:tag-multiple'
        }
      },
      {
        path: 'lists',
        component: 'views/Music/SongLists',
        name: 'MusicSongLists',
        meta: {
          title: '歌单管理',
          icon: 'mdi:playlist-music'
        }
      },
      {
        path: 'lyrics',
        component: 'views/Music/Lyrics',
        name: 'MusicLyrics',
        meta: {
          title: '歌词管理',
          icon: 'mdi:file-music'
        }
      },
      {
        path: 'hot-searches',
        component: 'views/Music/HotSearches',
        name: 'MusicHotSearches',
        meta: {
          title: '热搜管理',
          icon: 'mdi:trending-up'
        }
      }
    ]
  },
  {
    path: '/system',
    component: '#',
    redirect: '/system/settings',
    name: 'System',
    meta: {
      title: '系统管理',
      icon: 'mdi:cog'
    },
    children: [
      {
        path: 'settings',
        component: 'views/System/SiteSettings',
        name: 'SystemSiteSettings',
        meta: {
          title: '系统配置',
          icon: 'mdi:settings'
        }
      },
      {
        path: 'banners',
        component: 'views/System/Banners',
        name: 'SystemBanners',
        meta: {
          title: '轮播图管理',
          icon: 'mdi:image-multiple'
        }
      }
    ]
  },
  {
    path: '/user',
    component: '#',
    redirect: '/user/list',
    name: 'AppUserManage',
    meta: {
      title: '用户管理',
      icon: 'mdi:account-group'
    },
    children: [
      {
        path: 'list',
        component: 'views/User/Users',
        name: 'AppUserList',
        meta: {
          title: '用户列表',
          icon: 'mdi:account-group'
        }
      }
    ]
  },
  {
    path: '/help',
    component: '#',
    redirect: '/help/content',
    name: 'Help',
    meta: {
      title: '帮助与反馈',
      icon: 'mdi:help-circle'
    },
    children: [
      {
        path: 'content',
        component: 'views/Help/HelpContent',
        name: 'HelpContent',
        meta: {
          title: '帮助内容',
          icon: 'mdi:file-document-outline'
        }
      },
      {
        path: 'feedback',
        component: 'views/Help/Feedbacks',
        name: 'HelpFeedbacks',
        meta: {
          title: '用户反馈',
          icon: 'mdi:message-text'
        }
      }
    ]
  },
  {
    path: '/about',
    component: '#',
    redirect: '/about/index',
    name: 'About',
    meta: {
      title: '关于',
      icon: 'mdi:information-outline'
    },
    children: [
      {
        path: 'index',
        component: 'views/About/About',
        name: 'AboutIndex',
        meta: {
          title: '关于',
          icon: 'mdi:information-outline'
        }
      }
    ]
  }
]
