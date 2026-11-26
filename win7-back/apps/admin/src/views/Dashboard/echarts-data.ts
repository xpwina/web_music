import type { EChartsOption } from 'echarts'
import type { DashboardStatItem, DashboardTrendPoint } from '@/api/dashboard/analysis/types'

export const createLineOptions = (data: DashboardTrendPoint[]): EChartsOption => ({
  title: {
    text: '近30天趋势',
    left: 'center'
  },
  xAxis: {
    type: 'category',
    data: data.map((item) => item.name),
    boundaryGap: false,
    axisTick: { show: false }
  },
  grid: {
    left: 20,
    right: 20,
    bottom: 20,
    top: 80,
    containLabel: true
  },
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'cross' },
    padding: [5, 10]
  },
  yAxis: {
    type: 'value',
    axisTick: { show: false }
  },
  legend: {
    data: ['新增用户', '播放次数'],
    top: 50
  },
  series: [
    {
      name: '新增用户',
      type: 'line',
      smooth: true,
      data: data.map((item) => item.newUsers),
      animationDuration: 2800,
      animationEasing: 'cubicInOut'
    },
    {
      name: '播放次数',
      type: 'line',
      smooth: true,
      data: data.map((item) => item.plays),
      animationDuration: 2800,
      animationEasing: 'quadraticOut'
    }
  ]
})

export const createPieOptions = (data: DashboardStatItem[]): EChartsOption => ({
  title: {
    text: '歌曲类型分布',
    left: 'center'
  },
  tooltip: {
    trigger: 'item',
    formatter: '{a} <br/>{b} : {c} ({d}%)'
  },
  legend: {
    orient: 'vertical',
    left: 'left',
    data: data.map((item) => item.name)
  },
  series: [
    {
      name: '歌曲类型',
      type: 'pie',
      radius: '55%',
      center: ['50%', '60%'],
      data: data.map((item) => ({ name: item.name, value: item.value }))
    }
  ]
})

export const createBarOptions = (data: DashboardStatItem[]): EChartsOption => ({
  title: {
    text: '近7天播放活跃',
    left: 'center'
  },
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' }
  },
  grid: {
    left: 50,
    right: 20,
    bottom: 20
  },
  xAxis: {
    type: 'category',
    data: data.map((item) => item.name),
    axisTick: { alignWithLabel: true }
  },
  yAxis: { type: 'value' },
  series: [
    {
      name: '播放次数',
      type: 'bar',
      data: data.map((item) => item.value)
    }
  ]
})
