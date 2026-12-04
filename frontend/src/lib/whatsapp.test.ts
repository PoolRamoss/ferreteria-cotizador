import { describe, expect, it } from 'vitest'
import type { QuotationDetail } from '../api/types'
import { buildWhatsappMessage, buildWhatsappUrl, normalizePhone } from './whatsapp'

const quote = (itemCount = 2): QuotationDetail => ({
  id: 1,
  number: 'COT-0007',
  status: 'DRAFT',
  customerId: 3,
  customerName: 'María Flores',
  customerPhone: '987 654 321',
  issuedAt: '2026-12-04',
  validUntil: '2026-12-11',
  expired: false,
  total: 388.22,
  subtotal: 329,
  igvRate: 0.18,
  igv: 59.22,
  items: Array.from({ length: itemCount }, (_, i) => ({
    id: i + 1,
    productId: i + 1,
    productName: `Producto ${i + 1}`,
    unit: i === 0 ? ('BAG' as const) : ('KG' as const),
    unitPrice: 32.9,
    quantity: i === 0 ? 10 : 2.5,
    discountPct: 0,
    lineTotal: 329,
  })),
})

describe('whatsapp', () => {
  it('agrega el código de país a celulares peruanos de 9 dígitos', () => {
    expect(normalizePhone('987 654 321')).toBe('51987654321')
    expect(normalizePhone('+51 987-654-321')).toBe('51987654321')
    expect(normalizePhone('51987654321')).toBe('51987654321')
    expect(normalizePhone('(01) 555-0100')).toBe('015550100')
  })

  it('el mensaje incluye número, cliente, líneas, IGV, total y validez', () => {
    const text = buildWhatsappMessage(quote())
    expect(text).toContain('Hola María Flores')
    expect(text).toContain('*COT-0007*')
    expect(text).toContain('• 10 bolsa(s) Producto 1 — S/ 329.00')
    expect(text).toContain('• 2.5 kg Producto 2')
    expect(text).toContain('IGV (18 %): S/ 59.22')
    expect(text).toContain('*Total: S/ 388.22*')
    expect(text).toContain('Válida hasta el 11/12/2026')
  })

  it('limita las líneas para no exceder el largo de la URL', () => {
    const text = buildWhatsappMessage(quote(30))
    expect(text).toContain('… y 18 producto(s) más')
    expect(text.split('\n').filter((l) => l.startsWith('•'))).toHaveLength(13)
  })

  it('la URL apunta a wa.me con el texto codificado', () => {
    const url = buildWhatsappUrl(quote())
    expect(url.startsWith('https://wa.me/51987654321?text=')).toBe(true)
    const text = decodeURIComponent(url.split('?text=')[1])
    expect(text).toBe(buildWhatsappMessage(quote()))
  })
})
