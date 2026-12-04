import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { api } from '../api/client'
import { useLowStock, useMovements } from '../api/hooks'
import type { MovementInput, MovementType, Product } from '../api/types'
import { ProductPicker } from '../components/ProductPicker'
import { useToast } from '../components/Toast'
import { EmptyState, ErrorBox, Field, PageHeader, Pagination, Spinner } from '../components/ui'
import { applyServerErrors, messageOf } from '../lib/errors'
import { allowsDecimals, formatDateTime, formatQuantity, MANUAL_REASONS, REASON_LABELS, UNIT_SHORT } from '../lib/format'
import { decimalText } from '../lib/validation'

/** Fecha y hora local en el formato de <input type="datetime-local">. */
const nowLocal = () => new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16)

const schema = z.object({
  quantity: decimalText(3, 'Ingresa la cantidad', 'La cantidad').refine((v) => Number(v) > 0, 'La cantidad debe ser mayor a 0'),
  reason: z.string().min(1, 'Selecciona el motivo'),
  note: z.string().trim().max(255, 'La nota no puede superar los 255 caracteres'),
  occurredAt: z.string().min(1, 'Indica la fecha'),
})
type FormValues = z.infer<typeof schema>

export function Stock() {
  const low = useLowStock()
  const [product, setProduct] = useState<Product | null>(null)
  const [type, setType] = useState<MovementType>('IN')

  return (
    <>
      <PageHeader title="Stock" subtitle="Entradas, salidas y alertas de stock bajo" />

      {low.data && low.data.length > 0 && (
        <div className="alert alert-warn" style={{ alignItems: 'flex-start', flexDirection: 'column' }} role="alert">
          <strong>
            ⚠ {low.data.length} {low.data.length === 1 ? 'producto con stock bajo' : 'productos con stock bajo'}
          </strong>
          <div className="row">
            {low.data.map((p) => (
              <button
                key={p.id}
                className="chip"
                style={{ border: 0, cursor: 'pointer', background: '#fff' }}
                onClick={() => {
                  setProduct(p)
                  setType('IN')
                  window.scrollTo({ top: 0, behavior: 'smooth' })
                }}
                title="Registrar entrada de este producto"
              >
                {p.name} · {formatQuantity(p.currentStock)}/{formatQuantity(p.minStock)} {UNIT_SHORT[p.unit]}
              </button>
            ))}
          </div>
        </div>
      )}

      <MovementForm product={product} setProduct={setProduct} type={type} setType={setType} />
      <History />
    </>
  )
}

function MovementForm({
  product,
  setProduct,
  type,
  setType,
}: {
  product: Product | null
  setProduct: (p: Product | null) => void
  type: MovementType
  setType: (t: MovementType) => void
}) {
  const queryClient = useQueryClient()
  const toast = useToast()
  const [productError, setProductError] = useState<string>()
  const [serverError, setServerError] = useState<string>()

  const {
    register,
    handleSubmit,
    setError,
    reset,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { quantity: '', reason: MANUAL_REASONS.IN[0], note: '', occurredAt: nowLocal() },
  })

  function changeType(next: MovementType) {
    setType(next)
    setValue('reason', MANUAL_REASONS[next][0])
  }

  async function submit(values: FormValues) {
    setServerError(undefined)
    if (!product) {
      setProductError('Selecciona un producto')
      return
    }
    if (!allowsDecimals(product.unit) && Number(values.quantity) % 1 !== 0) {
      setError('quantity', { message: 'Este producto solo admite cantidades enteras' })
      return
    }
    if (type === 'OUT' && Number(values.quantity) > product.currentStock) {
      setError('quantity', {
        message: `Stock insuficiente: disponible ${formatQuantity(product.currentStock)} ${UNIT_SHORT[product.unit]}`,
      })
      return
    }
    const body: MovementInput = {
      productId: product.id,
      type,
      quantity: values.quantity,
      reason: values.reason as MovementInput['reason'],
      note: values.note || undefined,
      occurredAt: new Date(values.occurredAt).toISOString(),
    }
    try {
      await api('/stock/movements', { method: 'POST', body })
      toast.success(type === 'IN' ? 'Entrada registrada' : 'Salida registrada')
      setProduct(null)
      reset({ quantity: '', reason: MANUAL_REASONS[type][0], note: '', occurredAt: nowLocal() })
      for (const key of ['products', 'stock-low', 'movements', 'dashboard']) {
        queryClient.invalidateQueries({ queryKey: [key] })
      }
    } catch (error) {
      setServerError(applyServerErrors(error, setError, ['quantity', 'reason', 'note', 'occurredAt']))
    }
  }

  return (
    <form className="card stack" style={{ marginBottom: 20 }} onSubmit={handleSubmit(submit)} noValidate>
      <div className="card-title">
        <h2>Registrar movimiento</h2>
      </div>
      {serverError && (
        <div className="alert alert-error" role="alert">
          {serverError}
        </div>
      )}

      <div className="segmented" role="group" aria-label="Tipo de movimiento">
        <button type="button" className={type === 'IN' ? 'on-in' : ''} onClick={() => changeType('IN')}>
          ↓ Entrada
        </button>
        <button type="button" className={type === 'OUT' ? 'on-out' : ''} onClick={() => changeType('OUT')}>
          ↑ Salida
        </button>
      </div>

      <Field label="Producto" error={productError}>
        {product ? (
          <div className="row">
            <span className="chip">
              {product.name}
              <button
                type="button"
                aria-label="Quitar producto"
                onClick={() => setProduct(null)}
              >
                ✕
              </button>
            </span>
            <span className={product.lowStock ? 'stock-warn' : 'muted'}>
              Stock actual: {formatQuantity(product.currentStock)} {UNIT_SHORT[product.unit]}
            </span>
          </div>
        ) : (
          <ProductPicker
            showPrice={false}
            onSelect={(p) => {
              setProduct(p)
              setProductError(undefined)
            }}
          />
        )}
      </Field>

      <div className="form-grid cols-2">
        <Field
          label={`Cantidad${product ? ` (${UNIT_SHORT[product.unit]})` : ''}`}
          error={errors.quantity?.message}
        >
          <input {...register('quantity')} inputMode="decimal" placeholder="0" />
        </Field>
        <Field label="Motivo" error={errors.reason?.message}>
          <select {...register('reason')}>
            {MANUAL_REASONS[type].map((r) => (
              <option key={r} value={r}>
                {REASON_LABELS[r]}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Fecha y hora" error={errors.occurredAt?.message}>
          <input type="datetime-local" max={nowLocal()} {...register('occurredAt')} />
        </Field>
        <Field label="Nota (opcional)" error={errors.note?.message}>
          <input {...register('note')} placeholder="Ej. Factura F001-123" maxLength={255} />
        </Field>
      </div>

      <div>
        <button className={`btn ${type === 'IN' ? 'btn-primary' : 'btn-danger'}`} disabled={isSubmitting}>
          {isSubmitting ? 'Registrando…' : type === 'IN' ? 'Registrar entrada' : 'Registrar salida'}
        </button>
      </div>
    </form>
  )
}

function History() {
  const [type, setType] = useState<MovementType | ''>('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [page, setPage] = useState(0)
  const [filterProduct, setFilterProduct] = useState<Product | null>(null)

  const movements = useMovements({
    productId: filterProduct?.id,
    type,
    from: from || undefined,
    to: to || undefined,
    page,
  })
  const data = movements.data
  const reset = <T,>(setter: (v: T) => void) => (v: T) => {
    setter(v)
    setPage(0)
  }

  return (
    <section>
      <div className="card-title">
        <h2>Historial de movimientos</h2>
      </div>
      <div className="form-grid cols-2" style={{ marginBottom: 14 }}>
        <Field label="Producto">
          {filterProduct ? (
            <span className="chip">
              {filterProduct.name}
              <button type="button" aria-label="Quitar filtro de producto" onClick={() => reset(setFilterProduct)(null)}>
                ✕
              </button>
            </span>
          ) : (
            <ProductPicker showPrice={false} placeholder="Todos los productos" onSelect={reset(setFilterProduct)} />
          )}
        </Field>
        <Field label="Tipo">
          <select value={type} onChange={(e) => reset(setType)(e.target.value as MovementType | '')}>
            <option value="">Entradas y salidas</option>
            <option value="IN">Solo entradas</option>
            <option value="OUT">Solo salidas</option>
          </select>
        </Field>
        <Field label="Desde">
          <input type="date" value={from} max={to || undefined} onChange={(e) => reset(setFrom)(e.target.value)} />
        </Field>
        <Field label="Hasta">
          <input type="date" value={to} min={from || undefined} onChange={(e) => reset(setTo)(e.target.value)} />
        </Field>
      </div>

      {movements.isError && <ErrorBox message={messageOf(movements.error)} onRetry={() => movements.refetch()} />}
      {movements.isLoading && <Spinner />}
      {data && data.content.length === 0 && (
        <div className="card">
          <EmptyState title="Sin movimientos" hint="No hay movimientos con los filtros elegidos." />
        </div>
      )}
      {data && data.content.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Producto</th>
                <th>Tipo</th>
                <th className="right">Cantidad</th>
                <th>Motivo</th>
                <th>Registró</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((m) => (
                <tr key={m.id}>
                  <td data-label="Fecha" className="nowrap">
                    {formatDateTime(m.occurredAt)}
                  </td>
                  <td className="primary">
                    <span>
                      {m.productName}
                      <br />
                      <span className="muted" style={{ fontWeight: 400, fontSize: '0.85rem' }}>
                        {m.productCode}
                        {m.note ? ` · ${m.note}` : ''}
                      </span>
                    </span>
                  </td>
                  <td data-label="Tipo">
                    <span className={`badge badge-${m.type.toLowerCase()}`}>{m.type === 'IN' ? 'Entrada' : 'Salida'}</span>
                  </td>
                  <td data-label="Cantidad" className="right mono">
                    <strong>
                      {m.type === 'IN' ? '+' : '−'}
                      {formatQuantity(m.quantity)}
                    </strong>{' '}
                    <span className="muted">{UNIT_SHORT[m.unit]}</span>
                  </td>
                  <td data-label="Motivo">{REASON_LABELS[m.reason]}</td>
                  <td data-label="Registró">{m.createdBy ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pagination page={data.page.number} totalPages={data.page.totalPages} onChange={setPage} />}
    </section>
  )
}
