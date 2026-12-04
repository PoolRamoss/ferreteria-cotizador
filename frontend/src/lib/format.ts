import type { MovementReason, QuotationStatus, Unit } from '../api/types'

const pen = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN', currencyDisplay: 'narrowSymbol' })
const qty = new Intl.NumberFormat('es-PE', { maximumFractionDigits: 3 })

/** 1234.5 -> "S/ 1,234.50" */
export const formatMoney = (value: number) => pen.format(value).replace('S/', 'S/ ').replace(/\s+/g, ' ')
export const formatQuantity = (value: number) => qty.format(value)

/** Nombre completo (desplegables y columnas). */
export const UNIT_LABELS: Record<Unit, string> = {
  UNIT: 'Unidad',
  KG: 'Kilogramo',
  BAG: 'Bolsa',
  METER: 'Metro',
  LITER: 'Litro',
  GALLON: 'Galón',
  BUCKET: 'Balde',
  BOX: 'Caja',
  ROLL: 'Rollo',
  PAIR: 'Par',
  SQUARE_METER: 'Metro cuadrado',
  SHEET: 'Plancha',
}

/** Abreviatura para acompañar cantidades: «25 kg», «3 bolsa(s)». */
export const UNIT_SHORT: Record<Unit, string> = {
  UNIT: 'u.',
  KG: 'kg',
  BAG: 'bolsa(s)',
  METER: 'm',
  LITER: 'L',
  GALLON: 'gal',
  BUCKET: 'balde(s)',
  BOX: 'caja(s)',
  ROLL: 'rollo(s)',
  PAIR: 'par(es)',
  SQUARE_METER: 'm²',
  SHEET: 'plancha(s)',
}

/** Solo lo que se mide admite decimales (debe coincidir con Unit.allowsDecimals del servidor). */
export const allowsDecimals = (unit: Unit) => ['KG', 'METER', 'LITER', 'SQUARE_METER'].includes(unit)

export const STATUS_LABELS: Record<QuotationStatus, string> = {
  DRAFT: 'Borrador',
  SENT: 'Enviada',
  ACCEPTED: 'Aceptada',
  REJECTED: 'Rechazada',
}

export const REASON_LABELS: Record<MovementReason, string> = {
  INITIAL: 'Stock inicial',
  PURCHASE: 'Compra a proveedor',
  RETURN: 'Devolución de cliente',
  ADJUSTMENT_IN: 'Ajuste de inventario (+)',
  QUOTATION_ACCEPTED: 'Cotización aceptada',
  DIRECT_SALE: 'Venta directa',
  DAMAGE: 'Merma o daño',
  ADJUSTMENT_OUT: 'Ajuste de inventario (−)',
}

export const MANUAL_REASONS: Record<'IN' | 'OUT', MovementReason[]> = {
  IN: ['PURCHASE', 'RETURN', 'ADJUSTMENT_IN'],
  OUT: ['DIRECT_SALE', 'DAMAGE', 'ADJUSTMENT_OUT'],
}

/** "2026-12-04" -> "04/12/2026" (sin pasar por Date para evitar desfases de zona horaria) */
export const formatDate = (iso: string) => {
  const [y, m, d] = iso.slice(0, 10).split('-')
  return `${d}/${m}/${y}`
}

export const formatDateTime = (iso: string) =>
  new Intl.DateTimeFormat('es-PE', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
    timeZone: 'America/Lima',
  })
    .format(new Date(iso))
    .replace(',', '')
