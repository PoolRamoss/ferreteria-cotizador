import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../auth/AuthContext'
import { Dashboard } from './Dashboard'

const payload = {
  salesThisMonth: { monthStart: '2026-12-01', total: 7275.4, quotationCount: 3 },
  lowStock: {
    count: 2,
    items: [
      { id: 1, code: 'SEG-003', name: 'Cerradura de embutir', unit: 'UNIT', minStock: 4, currentStock: 3 },
      { id: 2, code: 'PIN-004', name: 'Thinner acrílico', unit: 'UNIT', minStock: 8, currentStock: 6 },
    ],
  },
  pendingQuotations: {
    count: 4,
    total: 4425.83,
    latest: [
      { id: 7, number: 'COT-0007', status: 'DRAFT', customerName: 'Carpintería Don Lucho', total: 494.18, expired: false },
    ],
  },
  topQuoted: [
    { productId: 1, code: 'CEM-001', name: 'Cemento Portland tipo I', unit: 'BAG', quotationCount: 2, totalQuantity: 90 },
    { productId: 2, code: 'CAB-014', name: 'Cable THW 14 AWG', unit: 'METER', quotationCount: 1, totalQuantity: 200 },
  ],
}

function renderDashboard(data: unknown, status = 200) {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => new Response(JSON.stringify(data), { status, headers: { 'Content-Type': 'application/json' } })),
  )
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <AuthProvider>
        <MemoryRouter>
          <Dashboard />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  )
}

afterEach(() => vi.unstubAllGlobals())

describe('Dashboard', () => {
  it('muestra ventas del mes, stock bajo, pendientes y el top de productos', async () => {
    renderDashboard(payload)
    expect(await screen.findByText('S/ 7,275.40')).toBeInTheDocument()
    expect(screen.getByText(/3 cotizaciones aceptadas en diciembre de 2026/)).toBeInTheDocument()
    expect(screen.getByText('Cerradura de embutir')).toBeInTheDocument()
    expect(screen.getByText('COT-0007')).toBeInTheDocument()
    expect(screen.getByText('Cemento Portland tipo I')).toBeInTheDocument()
    expect(screen.getByText(/en 2 cotizaciones · 90 bolsa\(s\) en total/)).toBeInTheDocument()
  })

  it('muestra un mensaje claro cuando el servidor falla', async () => {
    renderDashboard({ detail: 'Ocurrió un error inesperado. Inténtalo nuevamente.' }, 500)
    expect(await screen.findByRole('alert')).toHaveTextContent('Ocurrió un error inesperado')
  })
})
