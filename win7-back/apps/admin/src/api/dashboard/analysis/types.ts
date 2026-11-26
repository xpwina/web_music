export interface DashboardStatItem {
  name: string
  value: number
}

export interface DashboardTrendPoint {
  name: string
  newUsers: number
  plays: number
}

export interface DashboardStats {
  userCount: number
  songCount: number
  songListCount: number
  pendingFeedbackCount: number
  songTypeDistribution: DashboardStatItem[]
  weeklyPlays: DashboardStatItem[]
  trend: DashboardTrendPoint[]
}
