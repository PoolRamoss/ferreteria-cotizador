import { Link } from 'react-router-dom'
import { useDashboard } from '../api/hooks'
import { useAuth } from '../auth/AuthContext'
import { EmptyState, ErrorBox, PageHeader, Spinner, StatusBadge } from '../components/ui'
import { messageOf } from '../lib/errors'
import { formatMoney, formatQuantity, UNIT_LABELS } from '../lib/format'

const monthName = (isoDate: string) =>
  new Intl.DateTimeFormat('es-PE', { month: 'long', year: 'numeric', timeZone: 'UTC' }).format(
    new Date(`${isoDate.slice(0, 10)}T12:00:00Z`),
  )

export function Dashboard() {
  const { user } = useAuth()
  const dashboard = useDashboard()

  return (
    <>
      <PageHeader
        title="Panel"
        subtitle={user ? `Hola, ${user.name}. Este es el resumen de tu negocio.` : undefined}
        actions={
          <Link className="btn btn-primary" to="/cotizaciones/nueva">
            + Nueva cotización
          </Link>
        }
      />
      {dashboard.isLoading && <Spinner />}
      {dashboard.isError && <ErrorBox message={messageOf(dashboard.error)} onRetry={() => dashboard.refetch()} />}
      {dashboard.data && <Content data={dashboard.data} />}
    </>
  )
}

function Content({ data }: { data: NonNullable<ReturnType<typeof useDashboard>['data']> }) {
  const { salesThisMonth: sales, lowStock, pendingQuotations: pending, topQuoted } = data
  const maxQuoted = Math.max(1, ...topQuoted.map((t) => t.quotationCount))

  return (
    <div className="stack">
      <div className="grid grid-3">
        <div className="card stat accent">
          <span className="label">Ventas del mes</span>
          <span className="value">{formatMoney(sales.total)}</span>
          <span className="sub">
            {sales.quotationCount} {sales.quotationCount === 1 ? 'cotización aceptada' : 'cotizaciones aceptadas'} en{' '}
            {monthName(sales.monthStart)}
          </span>
        </div>
        <Link to="/stock" className="card stat link-card">
          <span className="label">Stock bajo</span>
          <span className={`value ${lowStock.count > 0 ? 'danger' : ''}`}>{lowStock.count}</span>
          <span className="sub">{lowStock.count === 1 ? 'producto bajo el mínimo' : 'productos bajo el mínimo'}</span>
        </Link>
        <Link to="/cotizaciones" className="card stat link-card">
          <span className="label">Cotizaciones pendientes</span>
          <span className="value">{pending.count}</span>
          <span className="sub">{formatMoney(pending.total)} por cerrar (borradores y enviadas)</span>
        </Link>
      </div>

      <div className="grid grid-2">
        <section className="card">
          <div className="card-title">
            <h2>Productos con stock bajo</h2>
            <Link to="/stock">Ir a Stock →</Link>
          </div>
          {lowStock.items.length === 0 ? (
            <EmptyState title="Todo en orden" hint="Ningún producto está por debajo de su stock mínimo." />
          ) : (
            <ul className="list">
              {lowStock.items.map((p) => (
                <li key={p.id}>
                  <span className="name">
                    {p.name}
                    <br />
                    <span className="muted" style={{ fontWeight: 400, fontSize: '0.85rem' }}>
                      {p.code} · mínimo {formatQuantity(p.minStock)} {UNIT_LABELS[p.unit]}
                    </span>
                  </span>
                  <span className="badge badge-low nowrap">
                    {formatQuantity(p.currentStock)} {UNIT_LABELS[p.unit]}
                  </span>
                </li>
              ))}
            </ul>
          )}
          {lowStock.count > lowStock.items.length && (
            <p className="muted" style={{ marginTop: 10 }}>
              y {lowStock.count - lowStock.items.length} más…
            </p>
          )}
        </section>

        <section className="card">
          <div className="card-title">
            <h2>Cotizaciones pendientes</h2>
            <Link to="/cotizaciones">Ver todas →</Link>
          </div>
          {pending.latest.length === 0 ? (
            <EmptyState title="Sin pendientes" hint="No hay borradores ni cotizaciones enviadas por responder." />
          ) : (
            <ul className="list">
              {pending.latest.map((q) => (
                <li key={q.id}>
                  <span className="name">
                    <Link to={`/cotizaciones/${q.id}`}>{q.number}</Link>
                    <br />
                    <span className="muted" style={{ fontWeight: 400, fontSize: '0.85rem' }}>
                      {q.customerName}
                    </span>
                  </span>
                  <span style={{ textAlign: 'right' }}>
                    <strong className="mono">{formatMoney(q.total)}</strong>
                    <br />
                    <StatusBadge status={q.status} expired={q.expired} />
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <section className="card">
        <div className="card-title">
          <h2>Los 5 productos más cotizados</h2>
        </div>
        {topQuoted.length === 0 ? (
          <EmptyState title="Aún no hay cotizaciones" hint="Cuando cotices, aquí verás qué productos piden más." />
        ) : (
          <ol className="list" style={{ listStyle: 'none' }}>
            {topQuoted.map((t, index) => (
              <li key={t.productId}>
                <span className="rank">{index + 1}</span>
                <span className="grow">
                  <strong>{t.name}</strong>
                  <span className="muted" style={{ display: 'block', fontSize: '0.85rem' }}>
                    {t.code} · en {t.quotationCount} {t.quotationCount === 1 ? 'cotización' : 'cotizaciones'} ·{' '}
                    {formatQuantity(t.totalQuantity)} {UNIT_LABELS[t.unit]} en total
                  </span>
                  <span className="bar" aria-hidden="true">
                    <i style={{ width: `${(t.quotationCount / maxQuoted) * 100}%` }} />
                  </span>
                </span>
              </li>
            ))}
          </ol>
        )}
      </section>
    </div>
  )
}
