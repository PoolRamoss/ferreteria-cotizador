import type { QuotationDetail, Unit } from '../api/types'
import { formatDate, formatMoney, formatQuantity } from './format'

export const BUSINESS_NAME = 'Ferretería El Constructor'
const MAX_LINES = 12

const UNIT_SHORT: Record<Unit, string> = { UNIT: 'u.', KG: 'kg', BAG: 'bolsa(s)', METER: 'm' }

/** Deja solo dígitos y agrega el código de Perú (51) a los celulares de 9 dígitos. */
export function normalizePhone(raw: string): string {
  const digits = raw.replace(/\D/g, '')
  if (digits.length === 9 && digits.startsWith('9')) return `51${digits}`
  return digits
}

/** Resumen de la cotización listo para enviar por WhatsApp. */
export function buildWhatsappMessage(q: QuotationDetail): string {
  const lines = q.items.slice(0, MAX_LINES).map(
    (i) => `• ${formatQuantity(i.quantity)} ${UNIT_SHORT[i.unit]} ${i.productName} — ${formatMoney(i.lineTotal)}`,
  )
  if (q.items.length > MAX_LINES) {
    lines.push(`• … y ${q.items.length - MAX_LINES} producto(s) más`)
  }
  return [
    `Hola ${q.customerName}, te comparto la cotización *${q.number}* de ${BUSINESS_NAME}:`,
    '',
    ...lines,
    '',
    `Subtotal: ${formatMoney(q.subtotal)}`,
    `IGV (${Math.round(q.igvRate * 100)} %): ${formatMoney(q.igv)}`,
    `*Total: ${formatMoney(q.total)}*`,
    '',
    `Válida hasta el ${formatDate(q.validUntil)}. ¡Quedamos atentos a tu confirmación!`,
  ].join('\n')
}

export function buildWhatsappUrl(q: QuotationDetail): string {
  return `https://wa.me/${normalizePhone(q.customerPhone)}?text=${encodeURIComponent(buildWhatsappMessage(q))}`
}
