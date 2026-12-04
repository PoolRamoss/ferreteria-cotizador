import { describe, expect, it } from 'vitest'
import { decimalText, optionalDecimalText } from './validation'

describe('validation', () => {
  const money = decimalText(2, 'Ingresa el costo', 'El costo')

  it('acepta enteros y decimales dentro del límite', () => {
    expect(money.safeParse('10').success).toBe(true)
    expect(money.safeParse('10.5').success).toBe(true)
    expect(money.safeParse(' 32.90 ').success).toBe(true)
  })

  it('rechaza vacío, negativos, comas y demasiados decimales', () => {
    expect(money.safeParse('').error?.issues[0].message).toBe('Ingresa el costo')
    expect(money.safeParse('-1').success).toBe(false)
    expect(money.safeParse('1,5').success).toBe(false)
    expect(money.safeParse('1.234').error?.issues[0].message).toBe('El costo debe ser un número con hasta 2 decimales')
  })

  it('el campo opcional admite vacío', () => {
    const optional = optionalDecimalText(3, 'El stock inicial')
    expect(optional.safeParse('').success).toBe(true)
    expect(optional.safeParse('12.5').success).toBe(true)
    expect(optional.safeParse('abc').success).toBe(false)
  })
})
