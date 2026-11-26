import type { PageParams, PageResult } from '@/api/music'

export interface CrudColumn {
  prop: string
  label: string
  width?: number | string
  type?: 'image'
  formatter?: (row: any) => string
}

export interface CrudOption {
  label: string
  value: string | number
}

export interface CrudField {
  prop: string
  label: string
  type?: 'input' | 'number' | 'switch' | 'select' | 'textarea' | 'image'
  required?: boolean
  placeholder?: string
  tip?: string
  filterable?: boolean
  options?: CrudOption[]
  min?: number
  max?: number
}

export interface CrudApi<T> {
  page: (params: PageParams) => Promise<{ data: PageResult<T> }>
  create?: (data: T) => Promise<unknown>
  update: (id: number, data: T) => Promise<unknown>
  remove: (id: number) => Promise<unknown>
  upload?: (file: File) => Promise<{ data: string }>
}
