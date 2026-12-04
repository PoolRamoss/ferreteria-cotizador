import { z } from 'zod'

/** Texto numérico con hasta `decimals` decimales (usa punto decimal). */
export const decimalText = (decimals: number, requiredMessage: string, label = 'El valor') =>
  z
    .string()
    .trim()
    .min(1, requiredMessage)
    .regex(new RegExp(`^\\d+(\\.\\d{1,${decimals}})?$`), `${label} debe ser un número con hasta ${decimals} decimales`)

export const optionalDecimalText = (decimals: number, label: string) =>
  z
    .string()
    .trim()
    .refine((v) => v === '' || new RegExp(`^\\d+(\\.\\d{1,${decimals}})?$`).test(v), {
      message: `${label} debe ser un número con hasta ${decimals} decimales`,
    })
