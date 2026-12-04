import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useQuotations } from '../api/hooks'
import type { QuotationStatus } from '../api/types'
import { EmptyState, ErrorBox, PageHeader, Pagination, Spinner, StatusBadge } from '../components/ui'
import { messageOf } from '../lib/errors'
import { formatDate, formatMoney, STATUS_LABELS } from '../lib/format'
import { useDebounced } from '../lib/useDebounced'

const TABS: (QuotationStatus | '')[] = ['', 'DRAFT', 'SENT', 'ACCEPTED', 'REJECTED']

export function Quotations() {
  const [status, setStatus] = useState<QuotationStatus | ''>('')
  const [text, setText] = useState('')
  const [page, setPage] = useState(0)
  const navigate = useNavigate()
  const q = useDebounced(text.trim())
  const quotations = useQuotations({ status, q, page })
  const data = quotations.data

  return (
    <>
      <PageHeader
        title="Cotizaciones"
        subtitle={data ? `${data.page.totalElements} cotizaciones` : undefined}
        actions={
          <Link className="btn btn-primary" to="/cotizaciones/nueva">
            + Nueva cotización
          </Link>
        }
      />

      <div className="row" role="tablist" aria-label="Filtrar por estado" style={{ marginBottom: 12 }}>
        {TABS.map((tab) => (
          <button
            key={tab || 'all'}
            role="tab"
            aria-selected={status === tab}
            className={`btn btn-sm ${status === tab ? 'btn-primary' : ''}`}
            onClick={() => {
              setStatus(tab)
              setPage(0)
            }}
          >
            {tab === '' ? 'Todas' : STATUS_LABELS[tab]}
          </button>
        ))}
      </div>
      <label className="field" style={{ marginBottom: 14 }}>
        <span className="field-label">Buscar por número o cliente</span>
        <input
          type="search"
          placeholder="COT-0001 o nombre del cliente"
          value={text}
          onChange={(e) => {
            setText(e.target.value)
            setPage(0)
          }}
        />
      </label>

      {quotations.isError && <ErrorBox message={messageOf(quotations.error)} onRetry={() => quotations.refetch()} />}
      {quotations.isLoading && <Spinner />}
      {data && data.content.length === 0 && (
        <div className="card">
          <EmptyState
            title="No hay cotizaciones"
            hint="Crea tu primera cotización o cambia los filtros."
            action={
              <Link className="btn btn-primary" to="/cotizaciones/nueva">
                Nueva cotización
              </Link>
            }
          />
        </div>
      )}
      {data && data.content.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>N°</th>
                <th>Cliente</th>
                <th>Emisión</th>
                <th>Válida hasta</th>
                <th>Estado</th>
                <th className="right">Total</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((c) => (
                <tr key={c.id} style={{ cursor: 'pointer' }} onClick={() => navigate(`/cotizaciones/${c.id}`)}>
                  <td className="primary">
                    <Link to={`/cotizaciones/${c.id}`} onClick={(e) => e.stopPropagation()}>
                      {c.number}
                    </Link>
                  </td>
                  <td data-label="Cliente">{c.customerName}</td>
                  <td data-label="Emisión">{formatDate(c.issuedAt)}</td>
                  <td data-label="Válida hasta">{formatDate(c.validUntil)}</td>
                  <td data-label="Estado">
                    <StatusBadge status={c.status} expired={c.expired} />
                  </td>
                  <td data-label="Total" className="right mono">
                    <strong>{formatMoney(c.total)}</strong>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pagination page={data.page.number} totalPages={data.page.totalPages} onChange={setPage} />}
    </>
  )
}
