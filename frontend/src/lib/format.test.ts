import { describe, expect, it } from 'vitest'
import { formatDate, formatDateTime, formatMoney, formatQuantity } from './format'

describe('format', () => {
  it('formatea soles con separador de miles y dos decimales', () => {
    expect(formatMoney(1234.5)).toBe('S/ 1,234.50')
    expect(formatMoney(0)).toBe('S/ 0.00')
  })

  it('formatea cantidades con hasta 3 decimales', () => {
    expect(formatQuantity(2.5)).toBe('2.5')
    expect(formatQuantity(1200)).toBe('1,200')
  })

  it('formatea fechas ISO sin desfase de zona horaria', () => {
    expect(formatDate('2026-12-04')).toBe('04/12/2026')
    expect(formatDate('2026-01-01T00:00:00Z')).toBe('01/01/2026')
  })

  it('formatea fecha y hora en la zona horaria de Lima', () => {
    expect(formatDateTime('2026-12-04T15:30:00Z')).toBe('04/12/2026 10:30')
  })
})
