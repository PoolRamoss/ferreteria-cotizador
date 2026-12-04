import type { QueryClient } from '@tanstack/react-query'

/** Refresca todo lo que depende del stock y de las cotizaciones (listas, alertas y panel). */
export function invalidateBusinessData(queryClient: QueryClient) {
  for (const key of ['products', 'stock-low', 'movements', 'quotations', 'quotation', 'dashboard']) {
    queryClient.invalidateQueries({ queryKey: [key] })
  }
}
