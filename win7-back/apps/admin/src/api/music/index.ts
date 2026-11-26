import request from '@/request'

export interface PageParams {
  current: number
  size: number
  keyword?: string
  status?: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

export interface Song {
  id?: number
  name: string
  author?: string | null
  lrcId?: number | null
  playCount?: number
  collectCount?: number
  typeId?: number | null
  photo?: string | null
  link?: string | null
  isPrefer?: number
  isHot?: number
  canDownload?: number
  status?: number
  createTime?: string
  updateTime?: string
}

export interface SongMediaBatchStatus {
  running: boolean
  total: number
  processed: number
  success: number
  failed: number
}

export interface SongType {
  id?: number
  name: string
  status?: number
  createTime?: string
  updateTime?: string
}

export interface SongList {
  id?: number
  name: string
  userId?: number
  collectCount?: number
  totalPlayCount?: number
  photo?: string | null
  isPrefer?: number
  isHot?: number
  isOfficial?: number
  isPrivate?: number
  status?: number
  createTime?: string
  updateTime?: string
}

export interface HotSearch {
  id?: number
  keyword: string
  type?: number
  sort?: number
  status?: number
  createTime?: string
  updateTime?: string
}

export interface Lrc {
  id?: number
  path: string
  status?: number
  createTime?: string
  updateTime?: string
}

export interface AppUserOption {
  id: number
  username: string
  nickname?: string | null
}

export interface ArtistFetchResult {
  source: string
  author: string | null
}

export interface LyricsFetchResult {
  source: string
  path: string
  lrcId: number
}

export interface CoverFetchResult {
  source: string
  photo: string
}

export const getSongPage = (params: PageParams) =>
  request.get<PageResult<Song>>({ url: '/api/admin/songs/page', params })

export const getSongDetail = (id: number) =>
  request.get<Song>({ url: `/api/admin/songs/${id}` })

export const createSong = (data: Song) =>
  request.post<Song>({ url: '/api/admin/songs', data })

export const updateSong = (id: number, data: Song) =>
  request.put<Song>({ url: `/api/admin/songs/${id}`, data })

export const deleteSong = (id: number) =>
  request.delete({ url: `/api/admin/songs/${id}` })

export const batchDeleteSongs = (ids: number[]) =>
  request.post<number>({ url: '/api/admin/songs/batch/delete', data: { ids } })

export const batchUpdateSongType = (ids: number[], typeId: number | null) =>
  request.put<number>({ url: '/api/admin/songs/batch/type', data: { ids, typeId } })

export const cleanInvalidSongs = (dryRun = false) =>
  request.post<number>({ url: `/api/admin/songs/clean-invalid?dryRun=${dryRun}` })

export const startFetchMissingLyrics = () =>
  request.post<SongMediaBatchStatus>({ url: '/api/admin/songs/fetch-missing-lyrics' })

export const getFetchMissingLyricsStatus = () =>
  request.get<SongMediaBatchStatus>({ url: '/api/admin/songs/fetch-missing-lyrics/status' })

export const startFetchMissingCovers = () =>
  request.post<SongMediaBatchStatus>({ url: '/api/admin/songs/fetch-missing-covers' })

export const getFetchMissingCoversStatus = () =>
  request.get<SongMediaBatchStatus>({ url: '/api/admin/songs/fetch-missing-covers/status' })

export const uploadSong = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<Song>({ url: '/api/admin/songs/upload', data: formData })
}

export const fetchSongArtist = (id: number) =>
  request.post<ArtistFetchResult>({ url: `/api/admin/songs/${id}/fetch-artist` })

export const fetchSongLyrics = (id: number) =>
  request.post<LyricsFetchResult>({ url: `/api/admin/songs/${id}/fetch-lyrics` })

export const fetchSongCover = (id: number) =>
  request.post<CoverFetchResult>({ url: `/api/admin/songs/${id}/fetch-cover` })

export const getSongTypePage = (params: PageParams) =>
  request.get<PageResult<SongType>>({ url: '/api/admin/song-types/page', params })

export const createSongType = (data: SongType) =>
  request.post<SongType>({ url: '/api/admin/song-types', data })

export const updateSongType = (id: number, data: SongType) =>
  request.put<SongType>({ url: `/api/admin/song-types/${id}`, data })

export const deleteSongType = (id: number) =>
  request.delete({ url: `/api/admin/song-types/${id}` })

export const getSongTypeOptions = () =>
  request.get<SongType[]>({ url: '/api/admin/song-types/options' })

export const getSongListPage = (params: PageParams) =>
  request.get<PageResult<SongList>>({ url: '/api/admin/song-lists/page', params })

export const getSongListDetail = (id: number) =>
  request.get<SongList>({ url: `/api/admin/song-lists/${id}` })

export const createSongList = (data: SongList) =>
  request.post<SongList>({ url: '/api/admin/song-lists', data })

export const updateSongList = (id: number, data: SongList) =>
  request.put<SongList>({ url: `/api/admin/song-lists/${id}`, data })

export const deleteSongList = (id: number) =>
  request.delete({ url: `/api/admin/song-lists/${id}` })

export const uploadSongListCover = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<string>({ url: '/api/admin/song-lists/upload', data: formData })
}

export const getSongListSongIds = (id: number) =>
  request.get<number[]>({ url: `/api/admin/song-lists/${id}/song-ids` })

export const addSongsToSongList = (id: number, ids: number[]) =>
  request.post<number>({ url: `/api/admin/song-lists/${id}/songs`, data: { ids } })

export const getSongListSongs = (id: number) =>
  request.get<Song[]>({ url: `/api/admin/song-lists/${id}/songs` })

export const removeSongListSongs = (id: number, ids: number[]) =>
  request.post<number>({ url: `/api/admin/song-lists/${id}/songs/batch/delete`, data: { ids } })

export const sortSongListSongs = (id: number, ids: number[]) =>
  request.put<number>({ url: `/api/admin/song-lists/${id}/songs/sort`, data: { ids } })

export const getHotSearchPage = (params: PageParams) =>
  request.get<PageResult<HotSearch>>({ url: '/api/admin/hot-searches/page', params })

export const createHotSearch = (data: HotSearch) =>
  request.post<HotSearch>({ url: '/api/admin/hot-searches', data })

export const updateHotSearch = (id: number, data: HotSearch) =>
  request.put<HotSearch>({ url: `/api/admin/hot-searches/${id}`, data })

export const deleteHotSearch = (id: number) =>
  request.delete({ url: `/api/admin/hot-searches/${id}` })

export const getAppUserOptions = () =>
  request.get<AppUserOption[]>({ url: '/api/admin/app-users/options' })

export const getLrcPage = (params: PageParams) =>
  request.get<PageResult<Lrc>>({ url: '/api/admin/lrcs/page', params })

export const createLrc = (data: Lrc) =>
  request.post<Lrc>({ url: '/api/admin/lrcs', data })

export const updateLrc = (id: number, data: Lrc) =>
  request.put<Lrc>({ url: `/api/admin/lrcs/${id}`, data })

export const deleteLrc = (id: number) =>
  request.delete({ url: `/api/admin/lrcs/${id}` })

export const getLrcOptions = () =>
  request.get<Lrc[]>({ url: '/api/admin/lrcs/options' })

export const getLrcSongNames = () =>
  request.get<Record<string, string>>({ url: '/api/admin/lrcs/song-names' })
