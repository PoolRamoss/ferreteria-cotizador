export type Unit =
  | 'UNIT'
  | 'KG'
  | 'BAG'
  | 'METER'
  | 'LITER'
  | 'GALLON'
  | 'BUCKET'
  | 'BOX'
  | 'ROLL'
  | 'PAIR'
  | 'SQUARE_METER'
  | 'SHEET'
export type MovementType = 'IN' | 'OUT'
export type MovementReason =
  | 'INITIAL'
  | 'PURCHASE'
  | 'RETURN'
  | 'ADJUSTMENT_IN'
  | 'QUOTATION_ACCEPTED'
  | 'DIRECT_SALE'
  | 'DAMAGE'
  | 'ADJUSTMENT_OUT'
export type QuotationStatus = 'DRAFT' | 'SENT' | 'ACCEPTED' | 'REJECTED'

export interface Page<T> {
  content: T[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export interface User {
  id: number
  email: string
  name: string
}
export interface LoginResponse {
  token: string
  expiresAt: string
  user: User
}

export interface Category {
  id: number
  name: string
}

export interface Product {
  id: number
  code: string
  name: string
  categoryId: number
  categoryName: string
  unit: Unit
  cost: number
  salePrice: number
  minStock: number
  currentStock: number
  lowStock: boolean
  active: boolean
}

export interface ProductInput {
  code?: string
  name: string
  categoryId: number
  unit: Unit
  cost: string
  salePrice: string
  minStock: string
  initialStock?: string
}

export interface StockMovement {
  id: number
  productId: number
  productCode: string
  productName: string
  unit: Unit
  type: MovementType
  quantity: number
  reason: MovementReason
  note?: string
  referenceType?: string
  referenceId?: number
  occurredAt: string
  createdBy?: string
}

export interface MovementInput {
  productId: number
  type: MovementType
  quantity: string
  reason: MovementReason
  note?: string
  occurredAt?: string
}

export interface Customer {
  id: number
  name: string
  phone: string
}

export interface QuotationSummary {
  id: number
  number: string
  status: QuotationStatus
  customerId: number
  customerName: string
  customerPhone: string
  issuedAt: string
  validUntil: string
  expired: boolean
  total: number
}

export interface QuotationItem {
  id: number
  productId: number
  productName: string
  unit: Unit
  unitPrice: number
  quantity: number
  discountPct: number
  lineTotal: number
}

export interface QuotationDetail extends QuotationSummary {
  notes?: string
  items: QuotationItem[]
  subtotal: number
  igvRate: number
  igv: number
  acceptedAt?: string
}

export interface QuotationInput {
  customerId: number
  notes?: string
  items: { productId: number; quantity: string; discountPct: string }[]
}

export interface Dashboard {
  salesThisMonth: { monthStart: string; total: number; quotationCount: number }
  lowStock: { count: number; items: Product[] }
  pendingQuotations: { count: number; total: number; latest: QuotationSummary[] }
  topQuoted: {
    productId: number
    code: string
    name: string
    unit: Unit
    quotationCount: number
    totalQuantity: number
  }[]
}
