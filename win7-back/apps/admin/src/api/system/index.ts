import request from '@/request'
import type { PageParams, PageResult } from '@/api/music'

export type DefaultImageType = 'song-cover' | 'song-list-cover' | 'user-avatar'

export interface HelpContent {
  id?: number
  content: string
  status?: number
  createTime?: string
  updateTime?: string
}

export interface UserFeedback {
  id?: number
  userId?: number | null
  content: string
  contact?: string | null
  status?: number
  createTime?: string
  updateTime?: string
}

export interface AboutContent {
  version: string
  intro: string
  features: string
  contact: string
  copyright: string
}

export interface SiteSettings {
  siteName: string
  siteLogo: string
  defaultSongCover: string
  defaultSongListCover: string
  defaultUserAvatar: string
  icpNumber: string
  icpLink: string
}

export const getSiteSettings = () =>
  request.get<SiteSettings>({ url: '/api/admin/settings' })

export const getPublicSiteSettings = () =>
  request.get<SiteSettings>({ url: '/api/settings' })

export const updateSiteSettings = (data: SiteSettings) =>
  request.put<SiteSettings>({ url: '/api/admin/settings', data })

export const uploadSiteLogo = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<string>({ url: '/api/admin/settings/logo', data: formData })
}

export const uploadDefaultImage = (type: DefaultImageType, file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<string>({ url: `/api/admin/settings/defaults/${type}`, data: formData })
}

export const getHelpContentPage = (params: PageParams) =>
  request.get<PageResult<HelpContent>>({ url: '/api/admin/help/page', params })

export const createHelpContent = (data: HelpContent) =>
  request.post<HelpContent>({ url: '/api/admin/help', data })

export const updateHelpContent = (id: number, data: HelpContent) =>
  request.put<HelpContent>({ url: `/api/admin/help/${id}`, data })

export const deleteHelpContent = (id: number) =>
  request.delete({ url: `/api/admin/help/${id}` })

export const getFeedbackPage = (params: PageParams) =>
  request.get<PageResult<UserFeedback>>({ url: '/api/admin/feedback/page', params })

export const updateFeedback = (id: number, data: Partial<UserFeedback>) =>
  request.put<UserFeedback>({ url: `/api/admin/feedback/${id}`, data })

export const deleteFeedback = (id: number) => request.delete({ url: `/api/admin/feedback/${id}` })

export const getAboutContent = () => request.get<AboutContent>({ url: '/api/admin/about' })

export const getPublicAboutContent = () => request.get<AboutContent>({ url: '/api/about' })

export const updateAboutContent = (data: AboutContent) =>
  request.put<AboutContent>({ url: '/api/admin/about', data })
