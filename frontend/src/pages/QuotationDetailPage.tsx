import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api, downloadFile } from '../api/client'
import { useQuotation } from '../api/hooks'
import type { QuotationDetail } from '../api/types'
import { useToast } from '../components/Toast'
import { ConfirmDialog, ErrorBox, PageHeader, Spinner, StatusBadge } from '../components/ui'
import { messageOf } from '../lib/errors'
import { formatDate, formatDateTime, formatMoney, formatQuantity, UNIT_LABELS } from '../lib/format'
import { invalidateBusinessData } from '../lib/invalidate'
import { buildWhatsappUrl } from '../lib/whatsapp'

type Action = 'accept' | 'reject' | 'delete'

export function QuotationDetailPage() {
  const { id } = useParams()
  const quotationId = Number(id)
  const quotation = useQuotation(quotationId)
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const toast = useToast()
  const [confirm, setConfirm] = useState<Action | null>(null)
  const [actionError, setActionError] = useState<string>()
  const [downloading, setDownloading] = useState(false)

  const run = useMutation({
    mutationFn: async (action: Action | 'send') => {
      if (action === 'delete') return api(`/quotations/${quotationId}`, { method: 'DELETE' })
      return api<QuotationDetail>(`/quotations/${quotationId}/${action}`, { method: 'POST' })
    },
    onSuccess: (_data, action) => {
      invalidateBusinessData(queryClient)
      setConfirm(null)
      setActionError(undefined)
      if (action === 'delete') {
        toast.success('Cotización eliminada')
        navigate('/cotizaciones')
      } else if (action === 'accept') toast.success('Cotización aceptada: el stock se descontó automáticamente')
      else if (action === 'reject') toast.success('Cotización rechazada')
      else toast.success('Cotización marcada como enviada')
    },
    onError: (error) => {
      setConfirm(null)
      setActionError(messageOf(error))
      toast.error(messageOf(error))
    },
  })

  if (quotation.isLoading) return <Spinner />
  if (quotation.isError) return <ErrorBox message={messageOf(quotation.error)} onRetry={() => quotation.refetch()} />
  const q = quotation.data!
  const pending = q.status === 'DRAFT' || q.status === 'SENT'

  function openWhatsapp() {
    // Se abre de inmediato (dentro del clic) para que el navegador no bloquee la ventana.
    window.open(buildWhatsappUrl(q), '_blank', 'noopener')
    if (q.status === 'DRAFT') run.mutate('send')
  }

  async function downloadPdf() {
    setDownloading(true)
    try {
      await downloadFile(`/quotations/${q.id}/pdf`, `${q.number}.pdf`)
    } catch (error) {
      toast.error(messageOf(error))
    } finally {
      setDownloading(false)
    }
  }

  const stockLines = q.items.length

  return (
    <>
      <PageHeader
        title={q.number}
        subtitle={`Emitida el ${formatDate(q.issuedAt)} · válida hasta el ${formatDate(q.validUntil)}`}
        actions={<StatusBadge status={q.status} expired={q.expired} />}
      />

      {actionError && (
        <div className="alert alert-error" role="alert">
          <span>{actionError}</span>
          <button className="btn btn-sm" onClick={() => setActionError(undefined)}>
            Cerrar
          </button>
        </div>
      )}
      {q.expired && (
        <div className="alert alert-warn">
          Esta cotización venció el {formatDate(q.validUntil)}. Puedes aceptarla igualmente o crear una nueva con precios
          actualizados.
        </div>
      )}
      {q.status === 'ACCEPTED' && q.acceptedAt && (
        <div className="alert alert-info">
          Aceptada el {formatDateTime(q.acceptedAt)}. El stock de sus productos ya fue descontado.
        </div>
      )}

      <div className="stack">
        <div className="card">
          <dl className="kv" style={{ margin: 0 }}>
            <div>
              <dt>Cliente</dt>
              <dd>{q.customerName}</dd>
            </div>
            <div>
              <dt>Teléfono</dt>
              <dd>{q.customerPhone}</dd>
            </div>
            <div>
              <dt>Total</dt>
              <dd>{formatMoney(q.total)}</dd>
            </div>
          </dl>
        </div>

        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Producto</th>
                <th>Unidad</th>
                <th className="right">Cantidad</th>
                <th className="right">P. unit.</th>
                <th className="right">Dto.</th>
                <th className="right">Importe</th>
              </tr>
            </thead>
            <tbody>
              {q.items.map((i) => (
                <tr key={i.id}>
                  <td className="primary">{i.productName}</td>
                  <td data-label="Unidad">{UNIT_LABELS[i.unit]}</td>
                  <td data-label="Cantidad" className="right mono">
                    {formatQuantity(i.quantity)}
                  </td>
                  <td data-label="P. unit." className="right mono">
                    {formatMoney(i.unitPrice)}
                  </td>
                  <td data-label="Dto." className="right mono">
                    {i.discountPct > 0 ? `${formatQuantity(i.discountPct)} %` : '—'}
                  </td>
                  <td data-label="Importe" className="right mono">
                    <strong>{formatMoney(i.lineTotal)}</strong>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="card">
          <div className="totals">
            <div className="line">
              <span>Subtotal</span>
              <span className="mono">{formatMoney(q.subtotal)}</span>
            </div>
            <div className="line">
              <span>IGV ({Math.round(q.igvRate * 100)} %)</span>
              <span className="mono">{formatMoney(q.igv)}</span>
            </div>
            <div className="line grand">
              <span>Total</span>
              <span className="mono">{formatMoney(q.total)}</span>
            </div>
          </div>
        </div>

        {q.notes && (
          <div className="card">
            <strong>Observaciones</strong>
            <p style={{ margin: '6px 0 0' }}>{q.notes}</p>
          </div>
        )}

        <div className="row">
          <button className="btn btn-whatsapp" onClick={openWhatsapp}>
            Enviar por WhatsApp
          </button>
          <button className="btn" onClick={downloadPdf} disabled={downloading}>
            {downloading ? 'Generando…' : 'Descargar PDF'}
          </button>
          {q.status === 'DRAFT' && (
            <Link className="btn" to={`/cotizaciones/${q.id}/editar`}>
              Editar
            </Link>
          )}
          {pending && (
            <>
              <button className="btn btn-accent" onClick={() => setConfirm('accept')}>
                Cliente aceptó
              </button>
              <button className="btn" onClick={() => setConfirm('reject')}>
                Cliente rechazó
              </button>
            </>
          )}
          {q.status === 'DRAFT' && (
            <button className="btn btn-ghost" onClick={() => setConfirm('delete')}>
              Eliminar
            </button>
          )}
        </div>
      </div>

      {confirm === 'accept' && (
        <ConfirmDialog
          title="Cliente aceptó la cotización"
          message={`Se aceptará la cotización ${q.number} y se descontará automáticamente el stock de ${stockLines} ${
            stockLines === 1 ? 'producto' : 'productos'
          }. No se puede deshacer; si te equivocas, repón el stock con una entrada «Devolución de cliente» en la pestaña Stock.`}
          confirmLabel="Sí, aceptó: descontar stock"
          busy={run.isPending}
          onConfirm={() => run.mutate('accept')}
          onCancel={() => setConfirm(null)}
        />
      )}
      {confirm === 'reject' && (
        <ConfirmDialog
          title="Cliente rechazó la cotización"
          message={`¿Marcar la cotización ${q.number} como rechazada? No se modificará el stock.`}
          confirmLabel="Sí, la rechazó"
          danger
          busy={run.isPending}
          onConfirm={() => run.mutate('reject')}
          onCancel={() => setConfirm(null)}
        />
      )}
      {confirm === 'delete' && (
        <ConfirmDialog
          title="Eliminar borrador"
          message={`¿Eliminar el borrador ${q.number}? Esta acción no se puede deshacer.`}
          confirmLabel="Eliminar"
          danger
          busy={run.isPending}
          onConfirm={() => run.mutate('delete')}
          onCancel={() => setConfirm(null)}
        />
      )}
    </>
  )
}
