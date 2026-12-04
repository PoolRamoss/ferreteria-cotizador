import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { useCategories, useProducts } from '../api/hooks'
import type { Product } from '../api/types'
import { useToast } from '../components/Toast'
import { ConfirmDialog, EmptyState, ErrorBox, PageHeader, Pagination, Spinner } from '../components/ui'
import { messageOf } from '../lib/errors'
import { formatMoney, formatQuantity, UNIT_LABELS, UNIT_SHORT } from '../lib/format'
import { useDebounced } from '../lib/useDebounced'
import { ProductFormModal } from './ProductFormModal'

export function Products() {
  const [text, setText] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [lowStock, setLowStock] = useState(false)
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<Product | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Product | null>(null)

  const q = useDebounced(text.trim())
  const categories = useCategories()
  const products = useProducts({ q, categoryId: categoryId || undefined, lowStock, page })
  const queryClient = useQueryClient()
  const toast = useToast()

  const remove = useMutation({
    mutationFn: (product: Product) => api(`/products/${product.id}`, { method: 'DELETE' }),
    onSuccess: () => {
      toast.success('Producto dado de baja')
      setDeleting(null)
      queryClient.invalidateQueries({ queryKey: ['products'] })
      queryClient.invalidateQueries({ queryKey: ['stock-low'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error) => {
      toast.error(messageOf(error))
      setDeleting(null)
    },
  })

  const reset = <T,>(setter: (value: T) => void) => (value: T) => {
    setter(value)
    setPage(0)
  }

  const data = products.data
  return (
    <>
      <PageHeader
        title="Productos"
        subtitle={data ? `${data.page.totalElements} productos` : undefined}
        actions={
          <button className="btn btn-primary" onClick={() => setEditing('new')}>
            + Nuevo producto
          </button>
        }
      />

      <div className="filters">
        <label className="field">
          <span className="field-label">Buscar</span>
          <input
            type="search"
            placeholder="Nombre o código"
            value={text}
            onChange={(e) => reset(setText)(e.target.value)}
          />
        </label>
        <label className="field">
          <span className="field-label">Categoría</span>
          <select value={categoryId} onChange={(e) => reset(setCategoryId)(e.target.value)}>
            <option value="">Todas</option>
            {categories.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </label>
        <label className="check">
          <input type="checkbox" checked={lowStock} onChange={(e) => reset(setLowStock)(e.target.checked)} />
          Solo stock bajo
        </label>
      </div>

      {products.isError && <ErrorBox message={messageOf(products.error)} onRetry={() => products.refetch()} />}
      {products.isLoading && <Spinner />}

      {data && data.content.length === 0 && (
        <div className="card">
          <EmptyState
            title="No se encontraron productos"
            hint="Prueba con otra búsqueda o quita los filtros."
            action={
              <button className="btn btn-primary" onClick={() => setEditing('new')}>
                Crear producto
              </button>
            }
          />
        </div>
      )}

      {data && data.content.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Producto</th>
                <th>Unidad</th>
                <th className="right">Precio</th>
                <th className="right">Stock</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.content.map((p) => (
                <tr key={p.id} className={p.lowStock ? 'is-low' : ''}>
                  <td data-label="Código" className="mono nowrap">
                    {p.code}
                  </td>
                  <td className="primary">
                    <span>
                      {p.name}
                      <br />
                      <span className="muted" style={{ fontWeight: 400, fontSize: '0.85rem' }}>
                        {p.categoryName}
                      </span>
                    </span>
                  </td>
                  <td data-label="Unidad">{UNIT_LABELS[p.unit]}</td>
                  <td data-label="Precio (sin IGV)" className="right mono">
                    {formatMoney(p.salePrice)}
                  </td>
                  <td data-label="Stock" className="right">
                    <span className="mono">
                      {formatQuantity(p.currentStock)}{' '}
                      <span className="muted">/ mín. {formatQuantity(p.minStock)}</span>
                    </span>{' '}
                    {p.currentStock <= 0 ? <span className="badge badge-low">Agotado</span> : p.lowStock ? <span className="badge badge-low">Stock bajo</span> : <span className="badge badge-ok">OK</span>}
                  </td>
                  <td className="actions">
                    <button className="btn btn-sm" onClick={() => setEditing(p)}>
                      Editar
                    </button>
                    <button className="btn btn-sm btn-ghost" onClick={() => setDeleting(p)}>
                      Eliminar
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pagination page={data.page.number} totalPages={data.page.totalPages} onChange={setPage} />}

      {editing && <ProductFormModal product={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {deleting && (
        <ConfirmDialog
          title="Eliminar producto"
          message={`¿Dar de baja «${deleting.name}»? Dejará de aparecer en el catálogo; su historial de movimientos y cotizaciones se conserva.${
            deleting.currentStock > 0
              ? ` Ojo: aún tiene ${formatQuantity(deleting.currentStock)} ${UNIT_SHORT[deleting.unit]} en stock.`
              : ''
          }`}
          confirmLabel="Eliminar"
          danger
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleting)}
          onCancel={() => setDeleting(null)}
        />
      )}
    </>
  )
}
