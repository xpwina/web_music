import request from '@/request'
import type { DashboardStats } from './types'

export const getDashboardStatsApi = () => {
  return request.get<DashboardStats>({ url: '/api/admin/dashboard/stats' })
}
