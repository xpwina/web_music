import request from '@/request'
import { musicAdminRoutes } from '@/router/modules/music'
import type { LoginParams, LoginResult } from './types'

interface AdminTokenData {
  token: string
  tokenType: string
  expiresIn: number
  username: string
  nickname: string
  role: string
}

export const loginApi = async (data: LoginParams) => {
  const res = await request.post<AdminTokenData>({
    url: '/api/admin/auth/login',
    data
  })

  return {
    ...res,
    data: {
      accessToken: res.data.token,
      user: {
        username: res.data.username,
        nickname: res.data.nickname,
        role: res.data.role
      }
    } as LoginResult
  }
}

export const logoutApi = async () => {
  return { code: 200, data: null }
}

export interface ChangePasswordParams {
  oldPassword: string
  newPassword: string
}

export const changeAdminPasswordApi = (data: ChangePasswordParams) =>
  request.put({ url: '/api/admin/auth/password', data })

export const getRouteListApi = async () => {
  return {
    code: 200,
    data: musicAdminRoutes
  }
}
