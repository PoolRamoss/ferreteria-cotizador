import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { api } from '../api/client'
import { useCategories } from '../api/hooks'
import type { Product, ProductInput, Unit } from '../api/types'
import { Field, Modal } from '../components/ui'
import { useToast } from '../components/Toast'
import { applyServerErrors } from '../lib/errors'
import { UNIT_LABELS } from '../lib/format'
import { decimalText, optionalDecimalText } from '../lib/validation'

const schema = z.object({
  // Opcional: si queda vacío, el servidor genera uno con el prefijo de la categoría (ej. CEM-004).
  code: z
    .string()
    .trim()
    .max(30, 'El código no puede superar los 30 caracteres')
    .refine((v) => v === '' || /^[A-Za-z0-9._-]+$/.test(v), 'Solo letras, números, punto, guion y guion bajo'),
  name: z.string().trim().min(1, 'Ingresa el nombre').max(160, 'El nombre no puede superar los 160 caracteres'),
  categoryId: z.string().min(1, 'Selecciona una categoría'),
  unit: z.enum(Object.keys(UNIT_LABELS) as [Unit, ...Unit[]]),
  cost: decimalText(2, 'Ingresa el costo', 'El costo'),
  salePrice: decimalText(2, 'Ingresa el precio de venta', 'El precio'),
  minStock: decimalText(3, 'Ingresa el stock mínimo', 'El stock mínimo'),
  initialStock: optionalDecimalText(3, 'El stock inicial'),
})
type FormValues = z.infer<typeof schema>

const FIELDS = ['code', 'name', 'categoryId', 'unit', 'cost', 'salePrice', 'minStock', 'initialStock']

export function ProductFormModal({ product, onClose }: { product?: Product; onClose: () => void }) {
  const categories = useCategories()
  const queryClient = useQueryClient()
  const toast = useToast()
  const [serverError, setServerError] = useState<string>()
  const editing = Boolean(product)

  const {
    register,
    handleSubmit,
    setError,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: product
      ? {
          code: product.code,
          name: product.name,
          categoryId: String(product.categoryId),
          unit: product.unit,
          cost: product.cost.toFixed(2),
          salePrice: product.salePrice.toFixed(2),
          minStock: String(product.minStock),
          initialStock: '',
        }
      : { code: '', name: '', categoryId: '', unit: 'UNIT', cost: '', salePrice: '', minStock: '0', initialStock: '' },
  })

  const cost = Number(watch('cost'))
  const price = Number(watch('salePrice'))
  const belowCost = cost > 0 && price > 0 && price < cost

  async function submit(values: FormValues) {
    setServerError(undefined)
    const body: ProductInput = {
      code: values.code.trim() || undefined,
      name: values.name.trim(),
      categoryId: Number(values.categoryId),
      unit: values.unit,
      cost: values.cost,
      salePrice: values.salePrice,
      minStock: values.minStock,
    }
    if (!editing && values.initialStock) body.initialStock = values.initialStock
    try {
      const saved = product
        ? await api<Product>(`/products/${product.id}`, { method: 'PUT', body })
        : await api<Product>('/products', { method: 'POST', body })
      await queryClient.invalidateQueries({ queryKey: ['products'] })
      queryClient.invalidateQueries({ queryKey: ['stock-low'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
      toast.success(editing ? 'Producto actualizado' : `Producto creado con código ${saved.code}`)
      onClose()
    } catch (error) {
      setServerError(applyServerErrors(error, setError, FIELDS))
    }
  }

  return (
    <Modal
      title={editing ? 'Editar producto' : 'Nuevo producto'}
      onClose={onClose}
      footer={
        <>
          <button className="btn" type="button" onClick={onClose} disabled={isSubmitting}>
            Cancelar
          </button>
          <button className="btn btn-primary" form="product-form" disabled={isSubmitting}>
            {isSubmitting ? 'Guardando…' : 'Guardar'}
          </button>
        </>
      }
    >
      <form id="product-form" className="form-grid cols-2" onSubmit={handleSubmit(submit)} noValidate>
        {serverError && (
          <div className="alert alert-error span-2" role="alert">
            {serverError}
          </div>
        )}
        <Field
          label={editing ? 'Código' : 'Código (opcional)'}
          error={errors.code?.message}
          hint={editing ? undefined : 'Déjalo vacío y se genera solo según la categoría (ej. CEM-004)'}
        >
          <input
            {...register('code')}
            placeholder={editing ? undefined : 'Automático'}
            autoComplete="off"
            readOnly={editing}
            aria-readonly={editing}
            style={editing ? { background: 'var(--bg)' } : undefined}
          />
        </Field>
        <Field label="Categoría" error={errors.categoryId?.message}>
          <select {...register('categoryId')}>
            <option value="">Selecciona…</option>
            {categories.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </Field>
        <div className="span-2">
          <Field label="Nombre" error={errors.name?.message}>
            <input {...register('name')} placeholder="Cemento Portland tipo I 42.5 kg" autoComplete="off" />
          </Field>
        </div>
        <Field label="Unidad" error={errors.unit?.message}>
          <select {...register('unit')}>
            {Object.entries(UNIT_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Stock mínimo" error={errors.minStock?.message} hint="Se avisa cuando el stock llegue a este valor o menos (0 = solo avisar al agotarse)">
          <input {...register('minStock')} inputMode="decimal" />
        </Field>
        <Field label="Costo (S/)" error={errors.cost?.message}>
          <input {...register('cost')} inputMode="decimal" placeholder="0.00" />
        </Field>
        <Field
          label="Precio de venta (S/, sin IGV)"
          error={errors.salePrice?.message}
          hint={belowCost ? undefined : 'El IGV (18 %) se agrega en la cotización'}
        >
          <input {...register('salePrice')} inputMode="decimal" placeholder="0.00" />
        </Field>
        {belowCost && (
          <div className="alert alert-warn span-2">El precio de venta es menor al costo: venderás con pérdida.</div>
        )}
        {!editing && (
          <div className="span-2">
            <Field
              label="Stock inicial (opcional)"
              error={errors.initialStock?.message}
              hint="Se registra como un movimiento de entrada con motivo «Stock inicial»"
            >
              <input {...register('initialStock')} inputMode="decimal" placeholder="0" />
            </Field>
          </div>
        )}
        {editing && (
          <p className="muted span-2" style={{ margin: 0 }}>
            El stock no se edita aquí: se calcula a partir de los movimientos (pestaña Stock).
          </p>
        )}
      </form>
    </Modal>
  )
}
