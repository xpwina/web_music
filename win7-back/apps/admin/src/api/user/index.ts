import request from '@/request'
import type { PageParams, PageResult } from '@/api/music'

export interface AppUserItem {
  id?: number
  username: string
  nickname: string
  avatar?: string | null
  sex?: number
  signature?: string | null
  status?: number
  createTime?: string
  updateTime?: string
}

export interface UpdateAppUserParams {
  nickname: string
  sex: number
  signature: string
  status: number
}

export const getAppUserPage = (params: PageParams) =>
  request.get<PageResult<AppUserItem>>({ url: '/api/admin/app-users/page', params })

export const updateAppUser = (id: number, data: UpdateAppUserParams) =>
  request.put<AppUserItem>({ url: `/api/admin/app-users/${id}`, data })

export const resetAppUserPassword = (id: number, newPassword: string) =>
  request.post({ url: `/api/admin/app-users/${id}/reset-password`, data: { newPassword } })
