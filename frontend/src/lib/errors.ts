import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '../api/client'

export const messageOf = (error: unknown) =>
  error instanceof ApiError ? error.message : 'Ocurrió un error inesperado. Inténtalo nuevamente.'

/**
 * Muestra los errores de campo que devuelve el servidor junto a cada input.
 * Devuelve un mensaje general cuando el error no corresponde a ningún campo del formulario.
 */
export function applyServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly string[],
): string | undefined {
  if (!(error instanceof ApiError)) return messageOf(error)
  let matched = false
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    if (fields.includes(field)) {
      setError(field as Path<T>, { type: 'server', message })
      matched = true
    }
  }
  return matched ? undefined : error.message
}
