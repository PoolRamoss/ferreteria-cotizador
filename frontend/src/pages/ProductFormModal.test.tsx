import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ToastProvider } from '../components/Toast'
import { ProductFormModal } from './ProductFormModal'

function renderModal(onClose = vi.fn()) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <ToastProvider>
        <ProductFormModal onClose={onClose} />
      </ToastProvider>
    </QueryClientProvider>,
  )
  return onClose
}

function mockApi(postResponse: { status: number; body: unknown }) {
  const fetchMock = vi.fn(async (_url: string, init?: RequestInit) => {
    if (init?.method === 'POST') {
      return new Response(JSON.stringify(postResponse.body), {
        status: postResponse.status,
        headers: { 'Content-Type': 'application/json' },
      })
    }
    return new Response(JSON.stringify([{ id: 1, name: 'Herramientas' }]), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => vi.unstubAllGlobals())

describe('ProductFormModal', () => {
  it('muestra los errores de validación en español antes de enviar', async () => {
    const fetchMock = mockApi({ status: 201, body: {} })
    renderModal()
    await userEvent.type(screen.getByLabelText(/^Código/), 'mal código!')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

    expect(await screen.findByText('Solo letras, números, punto, guion y guion bajo')).toBeInTheDocument()
    expect(screen.getByText('Ingresa el nombre')).toBeInTheDocument()
    expect(screen.getByText('Selecciona una categoría')).toBeInTheDocument()
    expect(screen.getByText('Ingresa el costo')).toBeInTheDocument()
    expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false)
  })

  it('advierte cuando el precio de venta es menor al costo', async () => {
    mockApi({ status: 201, body: {} })
    renderModal()
    await userEvent.type(screen.getByLabelText(/^Costo/), '50')
    await userEvent.type(screen.getByLabelText(/^Precio de venta/), '40')
    expect(await screen.findByText(/venderás con pérdida/)).toBeInTheDocument()
  })

  it('muestra junto al campo el error que devuelve el servidor (código duplicado)', async () => {
    mockApi({
      status: 409,
      body: { detail: 'Ya existe un producto con el código CEM-001', errors: { code: 'Ya existe un producto con el código CEM-001' } },
    })
    const onClose = renderModal()
    await screen.findByRole('option', { name: 'Herramientas' })

    await userEvent.type(screen.getByLabelText(/^Código/), 'cem-001')
    await userEvent.type(screen.getByLabelText('Nombre'), 'Cemento')
    await userEvent.selectOptions(screen.getByLabelText('Categoría'), 'Herramientas')
    await userEvent.type(screen.getByLabelText(/^Costo/), '20')
    await userEvent.type(screen.getByLabelText(/^Precio de venta/), '30')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

    await waitFor(() => expect(screen.getByText('Ya existe un producto con el código CEM-001')).toBeInTheDocument())
    expect(onClose).not.toHaveBeenCalled()
  })

  it('cierra el modal cuando el servidor guarda el producto', async () => {
    const fetchMock = mockApi({ status: 201, body: { id: 9 } })
    const onClose = renderModal()
    await screen.findByRole('option', { name: 'Herramientas' })

    await userEvent.type(screen.getByLabelText(/^Código/), 'HER-100')
    await userEvent.type(screen.getByLabelText('Nombre'), 'Martillo')
    await userEvent.selectOptions(screen.getByLabelText('Categoría'), 'Herramientas')
    await userEvent.type(screen.getByLabelText(/^Costo/), '20')
    await userEvent.type(screen.getByLabelText(/^Precio de venta/), '30')
    await userEvent.type(screen.getByLabelText(/^Stock inicial/), '15')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

    await waitFor(() => expect(onClose).toHaveBeenCalled())
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    expect(JSON.parse(post[1]!.body as string)).toMatchObject({
      code: 'HER-100', categoryId: 1, cost: '20', salePrice: '30', initialStock: '15',
    })
  })

  it('permite crear un producto sin código: se envía vacío para que el servidor lo genere', async () => {
    const fetchMock = mockApi({ status: 201, body: { id: 10, code: 'HER-007' } })
    const onClose = renderModal()
    await screen.findByRole('option', { name: 'Herramientas' })

    await userEvent.type(screen.getByLabelText('Nombre'), 'Destornillador')
    await userEvent.selectOptions(screen.getByLabelText('Categoría'), 'Herramientas')
    await userEvent.type(screen.getByLabelText(/^Costo/), '5')
    await userEvent.type(screen.getByLabelText(/^Precio de venta/), '9')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

    await waitFor(() => expect(onClose).toHaveBeenCalled())
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    expect(JSON.parse(post[1]!.body as string)).not.toHaveProperty('code')
  })
})
