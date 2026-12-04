import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api } from './client'
import type { Category, Dashboard, Page, Product, StockMovement, MovementType } from './types'

export interface ProductFilters {
  q?: string
  categoryId?: string
  lowStock?: boolean
  page?: number
  size?: number
}

export const useCategories = () =>
  useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories'), staleTime: Infinity })

export const useProducts = (filters: ProductFilters) =>
  useQuery({
    queryKey: ['products', filters],
    queryFn: () => api<Page<Product>>('/products', { params: { ...filters, size: filters.size ?? 15 } }),
    placeholderData: keepPreviousData,
  })

export const useLowStock = () => useQuery({ queryKey: ['stock-low'], queryFn: () => api<Product[]>('/stock/low') })

export interface MovementFilters {
  productId?: number
  type?: MovementType | ''
  from?: string
  to?: string
  page?: number
}

export const useMovements = (filters: MovementFilters) =>
  useQuery({
    queryKey: ['movements', filters],
    queryFn: () => api<Page<StockMovement>>('/stock/movements', { params: { ...filters, size: 10 } }),
    placeholderData: keepPreviousData,
  })

export const useDashboard = () => useQuery({ queryKey: ['dashboard'], queryFn: () => api<Dashboard>('/dashboard') })
