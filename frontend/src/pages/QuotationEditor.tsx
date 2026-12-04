import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { ApiError, api } from '../api/client'
import { useQuotation } from '../api/hooks'
import type { Customer, Product, QuotationDetail, QuotationInput, Unit } from '../api/types'
import { CustomerPicker } from '../components/CustomerPicker'
import { ProductPicker } from '../components/ProductPicker'
import { useToast } from '../components/Toast'
import { ErrorBox, Field, PageHeader, Spinner } from '../components/ui'
import { messageOf } from '../lib/errors'
import { allowsDecimals, formatMoney, formatQuantity, UNIT_SHORT } from '../lib/format'
import { invalidateBusinessData } from '../lib/invalidate'
import { calculateTotals, lineError } from '../lib/quotationTotals'

interface Line {
  productId: number
  name: string
  code?: string
  unit: Unit
  unitPrice: number
  stock?: number
  quantity: string
  discountPct: string
}

const fromProduct = (p: Product): Line => ({
  productId: p.id,
  name: p.name,
  code: p.code,
  unit: p.unit,
  unitPrice: p.salePrice,
  stock: p.currentStock,
  quantity: '1',
  discountPct: '',
})

export function QuotationEditor() {
  const { id } = useParams()
  const editingId = id ? Number(id) : undefined
  const existing = useQuotation(editingId)

  if (editingId !== undefined) {
    if (existing.isLoading) return <Spinner />
    if (existing.isError) return <ErrorBox message={messageOf(existing.error)} onRetry={() => existing.refetch()} />
    if (existing.data && existing.data.status !== 'DRAFT') {
      return (
        <>
          <PageHeader title={existing.data.number} />
          <div className="alert alert-warn">Solo se pueden editar las cotizaciones en borrador.</div>
          <Link className="btn" to={`/cotizaciones/${editingId}`}>
            Volver a la cotización
          </Link>
        </>
      )
    }
  }
  return <EditorForm key={editingId ?? 'new'} existing={existing.data} />
}

function EditorForm({ existing }: { existing?: QuotationDetail }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const toast = useToast()

  const [customer, setCustomer] = useState<Customer | null>(
    existing ? { id: existing.customerId, name: existing.customerName, phone: existing.customerPhone } : null,
  )
  const [lines, setLines] = useState<Line[]>(
    existing
      ? existing.items.map((i) => ({
          productId: i.productId,
          name: i.productName,
          unit: i.unit,
          unitPrice: i.unitPrice,
          quantity: String(i.quantity),
          discountPct: i.discountPct ? String(i.discountPct) : '',
        }))
      : [],
  )
  const [notes, setNotes] = useState(existing?.notes ?? '')
  const [submitted, setSubmitted] = useState(false)
  const [serverError, setServerError] = useState<string[]>()
  const [busy, setBusy] = useState(false)
  const [justAdded, setJustAdded] = useState<number>()

  useEffect(() => {
    document.title = existing ? `Editar ${existing.number}` : 'Nueva cotización'
  }, [existing])

  const totals = useMemo(() => calculateTotals(lines), [lines])
  const lineErrors = lines.map((l) => lineError(l, !allowsDecimals(l.unit)))
  const hasLineErrors = lineErrors.some((e) => e.quantity || e.discount)
  const customerError = submitted && !customer ? 'Selecciona un cliente' : undefined
  const itemsError = submitted && lines.length === 0 ? 'Agrega al menos un producto' : undefined

  const update = (index: number, patch: Partial<Line>) =>
    setLines((current) => current.map((l, i) => (i === index ? { ...l, ...patch } : l)))

  async function save() {
    setSubmitted(true)
    setServerError(undefined)
    if (!customer || lines.length === 0 || hasLineErrors) return

    const body: QuotationInput = {
      customerId: customer.id,
      notes: notes.trim() || undefined,
      items: lines.map((l) => ({ productId: l.productId, quantity: l.quantity, discountPct: l.discountPct || '0' })),
    }
    setBusy(true)
    try {
      const saved = existing
        ? await api<QuotationDetail>(`/quotations/${existing.id}`, { method: 'PUT', body })
        : await api<QuotationDetail>('/quotations', { method: 'POST', body })
      invalidateBusinessData(queryClient)
      toast.success(existing ? 'Cotización actualizada' : `Cotización ${saved.number} creada`)
      navigate(`/cotizaciones/${saved.id}`)
    } catch (error) {
      const messages = [messageOf(error)]
      if (error instanceof ApiError) {
        for (const message of Object.values(error.fieldErrors)) {
          if (!messages.includes(message)) messages.push(message)
        }
      }
      setServerError(messages)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader
        title={existing ? `Editar ${existing.number}` : 'Nueva cotización'}
        subtitle="Los precios son sin IGV; el IGV (18 %) se suma al final."
      />

      {serverError && (
        <div className="alert alert-error" role="alert" style={{ display: 'block' }}>
          {serverError.map((m) => (
            <div key={m}>{m}</div>
          ))}
        </div>
      )}

      <div className="stack">
        <div className="card stack">
          <CustomerPicker value={customer} onChange={setCustomer} error={customerError} />
        </div>

        <div className="card">
          <div className="card-title">
            <h2>Productos</h2>
          </div>
          <Field label="Agregar producto" error={itemsError}>
            <ProductPicker
              excludeIds={lines.map((l) => l.productId)}
              onSelect={(p) => {
                setLines((current) => [...current, fromProduct(p)])
                setJustAdded(p.id)
              }}
            />
          </Field>

          {lines.length === 0 && !itemsError && (
            <p className="muted" style={{ marginTop: 12 }}>
              Busca un producto arriba para agregarlo a la cotización.
            </p>
          )}

          <div style={{ marginTop: 8 }}>
            {lines.map((line, index) => {
              const errors = submitted || line.quantity !== '' ? lineErrors[index] : {}
              const over = line.stock !== undefined && Number(line.quantity) > line.stock
              return (
                <div className="line-card" key={line.productId}>
                  <div>
                    <strong>{line.name}</strong>
                    <br />
                    <span className="muted">
                      {line.code ? `${line.code} · ` : ''}
                      {formatMoney(line.unitPrice)} / {UNIT_SHORT[line.unit]}
                    </span>
                    {over && (
                      <div className="stock-warn">
                        Stock disponible: {formatQuantity(line.stock!)} {UNIT_SHORT[line.unit]} (no podrás aceptarla
                        hasta reponer)
                      </div>
                    )}
                  </div>
                  <div className="line-inputs">
                    <Field label={`Cantidad (${UNIT_SHORT[line.unit]})`} error={errors.quantity}>
                      <input
                        inputMode="decimal"
                        autoFocus={line.productId === justAdded}
                        onFocus={(e) => e.target.select()}
                        value={line.quantity}
                        onChange={(e) => update(index, { quantity: e.target.value })}
                      />
                    </Field>
                    <Field label="Descuento %" error={errors.discount}>
                      <input
                        inputMode="decimal"
                        placeholder="0"
                        value={line.discountPct}
                        onChange={(e) => update(index, { discountPct: e.target.value })}
                      />
                    </Field>
                  </div>
                  <div className="line-total mono">{formatMoney(totals.lineTotals[index])}</div>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    aria-label={`Quitar ${line.name}`}
                    onClick={() => setLines((current) => current.filter((_, i) => i !== index))}
                  >
                    Quitar
                  </button>
                </div>
              )
            })}
          </div>

          {lines.length > 0 && (
            <div className="totals" style={{ marginTop: 14 }}>
              <div className="line">
                <span>Subtotal</span>
                <span className="mono">{formatMoney(totals.subtotal)}</span>
              </div>
              <div className="line">
                <span>IGV (18 %)</span>
                <span className="mono">{formatMoney(totals.igv)}</span>
              </div>
              <div className="line grand">
                <span>Total</span>
                <span className="mono">{formatMoney(totals.total)}</span>
              </div>
            </div>
          )}
        </div>

        <div className="card">
          <Field label="Observaciones (opcional)" hint="Aparecen en el PDF. Máximo 500 caracteres.">
            <textarea value={notes} maxLength={500} onChange={(e) => setNotes(e.target.value)} />
          </Field>
        </div>

        <div className="row">
          <button className="btn btn-primary" onClick={save} disabled={busy}>
            {busy ? 'Guardando…' : existing ? 'Guardar cambios' : 'Guardar borrador'}
          </button>
          <Link className="btn" to={existing ? `/cotizaciones/${existing.id}` : '/cotizaciones'}>
            Cancelar
          </Link>
        </div>
      </div>
    </>
  )
}
