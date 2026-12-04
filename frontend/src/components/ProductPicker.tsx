import { useEffect, useRef, useState } from 'react'
import { useProducts } from '../api/hooks'
import type { Product } from '../api/types'
import { formatMoney, formatQuantity, UNIT_LABELS } from '../lib/format'
import { useDebounced } from '../lib/useDebounced'

interface Props {
  onSelect: (product: Product) => void
  excludeIds?: number[]
  placeholder?: string
  showPrice?: boolean
}

/** Buscador de productos por nombre o código con lista desplegable. */
export function ProductPicker({ onSelect, excludeIds = [], placeholder = 'Buscar producto por nombre o código…', showPrice = true }: Props) {
  const [text, setText] = useState('')
  const [open, setOpen] = useState(false)
  const debounced = useDebounced(text, 250)
  const box = useRef<HTMLDivElement>(null)
  const { data, isFetching } = useProducts({ q: debounced, size: 8 })

  useEffect(() => {
    const close = (e: MouseEvent) => box.current && !box.current.contains(e.target as Node) && setOpen(false)
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  return (
    <div className="picker" ref={box}>
      <input
        type="search"
        value={text}
        placeholder={placeholder}
        aria-label="Buscar producto"
        onFocus={() => setOpen(true)}
        onChange={(e) => {
          setText(e.target.value)
          setOpen(true)
        }}
      />
      {open && (
        <div className="picker-results" role="listbox">
          {isFetching && !data && <div className="muted" style={{ padding: 12 }}>Buscando…</div>}
          {data?.content.length === 0 && <div className="muted" style={{ padding: 12 }}>Sin resultados</div>}
          {data?.content.map((p) => {
            const added = excludeIds.includes(p.id)
            return (
              <button
                type="button"
                key={p.id}
                disabled={added}
                onClick={() => {
                  onSelect(p)
                  setText('')
                  setOpen(false)
                }}
              >
                <span>
                  <strong>{p.name}</strong>
                  <br />
                  <span className="muted">
                    {p.code} · {p.categoryName}
                    {added ? ' · ya agregado' : ''}
                  </span>
                </span>
                <span className="right nowrap">
                  {showPrice && <strong>{formatMoney(p.salePrice)}</strong>}
                  {showPrice && <br />}
                  <span className={p.lowStock ? 'stock-warn' : 'muted'}>
                    Stock: {formatQuantity(p.currentStock)} {UNIT_LABELS[p.unit]}
                  </span>
                </span>
              </button>
            )
          })}
        </div>
      )}
    </div>
  )
}
