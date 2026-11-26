import request from '@/request'
import type { PageParams, PageResult } from '@/api/music'

export interface Banner {
  id?: number
  image: string
  link?: string | null
  status?: number
  createTime?: string
  updateTime?: string
}

export const getBannerPage = (params: PageParams) =>
  request.get<PageResult<Banner>>({ url: '/api/admin/banners/page', params })

export const createBanner = (data: Banner) =>
  request.post<Banner>({ url: '/api/admin/banners', data })

export const updateBanner = (id: number, data: Banner) =>
  request.put<Banner>({ url: `/api/admin/banners/${id}`, data })

export const deleteBanner = (id: number) =>
  request.delete({ url: `/api/admin/banners/${id}` })

export const uploadBannerImage = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<string>({ url: '/api/admin/banners/upload', data: formData })
}
