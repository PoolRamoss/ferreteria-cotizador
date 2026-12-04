import { describe, expect, it } from 'vitest'
import { calculateTotals, lineCents, lineError, toScaled } from './quotationTotals'

const line = (unitPrice: number | string, quantity: string, discountPct = '') => ({ unitPrice, quantity, discountPct })

/** Mismos casos que QuotationCalculatorTest del backend: ambos deben dar el mismo resultado. */
describe('calculateTotals (paridad con el servidor)', () => {
  it('una línea sin descuento', () => {
    expect(calculateTotals([line(32.9, '10')])).toMatchObject({ subtotal: 329, igv: 59.22, total: 388.22 })
  })

  it('descuento por línea', () => {
    const t = calculateTotals([line(100, '2', '10'), line(50, '1')])
    expect(t.lineTotals).toEqual([180, 50])
    expect(t).toMatchObject({ subtotal: 230, igv: 41.4, total: 271.4 })
  })

  it('el IGV se redondea HALF_UP a 2 decimales', () => {
    // 3 x 3.33 = 9.99 ; IGV = 1.7982 -> 1.80
    expect(calculateTotals([line(3.33, '3')])).toMatchObject({ subtotal: 9.99, igv: 1.8, total: 11.79 })
  })

  it('la línea se redondea HALF_UP', () => {
    expect(lineCents(line(0.01, '0.5'))).toBe(1n) // 0.005 -> 0.01
    expect(lineCents(line(0.15, '2.5'))).toBe(38n) // 0.375 -> 0.38
    expect(lineCents(line(45, '3', '12.5'))).toBe(11813n) // 118.125 -> 118.13
  })

  it('cantidades decimales (peso y longitud)', () => {
    const t = calculateTotals([line(6.5, '2.5'), line(3.2, '12.75')])
    expect(t.lineTotals).toEqual([16.25, 40.8])
    expect(t).toMatchObject({ subtotal: 57.05, igv: 10.27, total: 67.32 })
  })

  it('descuento del 100 % y cotización vacía', () => {
    expect(lineCents(line(45, '3', '100'))).toBe(0n)
    expect(calculateTotals([])).toEqual({ lineTotals: [], subtotal: 0, igv: 0, total: 0 })
  })

  it('evita los errores de coma flotante de Number', () => {
    // 1.005 * 100 = 100.49999999999999 en coma flotante; aquí 0.1 + 0.2 sí suma 0.30
    const t = calculateTotals([line(0.1, '1'), line(0.2, '1')])
    expect(t.subtotal).toBe(0.3)
  })

  it('las líneas inválidas cuentan como 0 en vez de romper el total', () => {
    expect(calculateTotals([line(10, 'abc'), line(10, '2')]).subtotal).toBe(20)
  })
})

describe('validación de líneas', () => {
  it('detecta cantidad vacía, cero y con demasiados decimales', () => {
    expect(lineError(line(10, '')).quantity).toBe('Ingresa la cantidad')
    expect(lineError(line(10, '0')).quantity).toBe('Debe ser mayor a 0')
    expect(lineError(line(10, '1.2345')).quantity).toBe('Hasta 3 decimales')
    expect(lineError(line(10, '2.5'))).toEqual({})
    expect(lineError(line(10, '2.5'), true).quantity).toBe('Solo cantidades enteras')
    expect(lineError(line(10, '3'), true)).toEqual({})
    expect(lineError(line(10, '3.000'), true)).toEqual({})
  })

  it('el descuento debe estar entre 0 y 100', () => {
    expect(lineError(line(10, '1', '100.01')).discount).toBe('Máximo 100 %')
    expect(lineError(line(10, '1', 'x')).discount).toBe('Número válido')
    expect(lineError(line(10, '1', '100'))).toEqual({})
  })

  it('toScaled convierte decimales a enteros escalados', () => {
    expect(toScaled('12.5', 3)).toBe(12500n)
    expect(toScaled(32.9, 2)).toBe(3290n)
    expect(toScaled('1.2345', 3)).toBeNull()
    expect(toScaled('-1', 2)).toBeNull()
  })
})
