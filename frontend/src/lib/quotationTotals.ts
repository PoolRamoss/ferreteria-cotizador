/**
 * Cálculo de totales de una cotización. Replica EXACTAMENTE la regla del servidor
 * (QuotationCalculator): aritmética entera con BigInt y redondeo HALF_UP a 2 decimales.
 *
 *   línea    = cantidad × precio × (1 − descuento %)
 *   subtotal = suma de líneas
 *   IGV      = 18 % del subtotal
 *   total    = subtotal + IGV
 *
 * El servidor es quien manda: esto solo sirve para mostrar el total en vivo mientras se edita.
 */
export const IGV_PERCENT = 18n

export interface LineInput {
  unitPrice: number | string
  quantity: string
  discountPct: string
}

export interface Totals {
  lineTotals: number[]
  subtotal: number
  igv: number
  total: number
}

/** "12.345" -> 12345n con scale 3. Devuelve null si no es un decimal válido o excede los decimales. */
export function toScaled(value: string | number, scale: number): bigint | null {
  const text = typeof value === 'number' ? value.toFixed(scale) : value.trim()
  const match = /^(\d+)(?:\.(\d+))?$/.exec(text)
  if (!match) return null
  const fraction = match[2] ?? ''
  if (fraction.length > scale) return null
  return BigInt(match[1] + fraction.padEnd(scale, '0'))
}

/** División entera con redondeo HALF_UP (solo para valores no negativos). */
const roundDiv = (numerator: bigint, denominator: bigint) => (2n * numerator + denominator) / (2n * denominator)

/** Importe de la línea en céntimos, o null si algún dato es inválido. */
export function lineCents(line: LineInput): bigint | null {
  const price = toScaled(line.unitPrice, 2)
  const quantity = toScaled(line.quantity, 3)
  const discount = toScaled(line.discountPct === '' ? '0' : line.discountPct, 2)
  if (price === null || quantity === null || discount === null || discount > 10000n) return null
  return roundDiv(price * quantity * (10000n - discount), 10_000_000n)
}

const toSoles = (cents: bigint) => Number(cents) / 100

export function calculateTotals(lines: LineInput[]): Totals {
  const cents = lines.map((l) => lineCents(l) ?? 0n)
  const subtotal = cents.reduce((sum, c) => sum + c, 0n)
  const igv = roundDiv(subtotal * IGV_PERCENT, 100n)
  return {
    lineTotals: cents.map(toSoles),
    subtotal: toSoles(subtotal),
    igv: toSoles(igv),
    total: toSoles(subtotal + igv),
  }
}

/** Mensaje de error para una cantidad o descuento, o undefined si es válido. */
export function lineError(line: LineInput, wholeOnly = false): { quantity?: string; discount?: string } {
  const errors: { quantity?: string; discount?: string } = {}
  const quantity = toScaled(line.quantity, 3)
  if (line.quantity.trim() === '') errors.quantity = 'Ingresa la cantidad'
  else if (quantity === null) errors.quantity = 'Hasta 3 decimales'
  else if (quantity === 0n) errors.quantity = 'Debe ser mayor a 0'
  else if (wholeOnly && quantity % 1000n !== 0n) errors.quantity = 'Solo cantidades enteras'
  const discount = toScaled(line.discountPct === '' ? '0' : line.discountPct, 2)
  if (discount === null) errors.discount = 'Número válido'
  else if (discount > 10000n) errors.discount = 'Máximo 100 %'
  return errors
}
