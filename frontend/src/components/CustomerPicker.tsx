import { useEffect, useRef, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { useCustomers } from '../api/hooks'
import type { Customer } from '../api/types'
import { applyServerErrors } from '../lib/errors'
import { useDebounced } from '../lib/useDebounced'
import { Field } from './ui'
import { useForm } from 'react-hook-form'

const PHONE = /^\+?[0-9 -]{7,20}$/

interface Props {
  value: Customer | null
  onChange: (customer: Customer | null) => void
  error?: string
}

/** Elige un cliente existente (por nombre o teléfono) o crea uno nuevo sin salir de la cotización. */
export function CustomerPicker({ value, onChange, error }: Props) {
  const [text, setText] = useState('')
  const [open, setOpen] = useState(false)
  const [creating, setCreating] = useState(false)
  const debounced = useDebounced(text.trim(), 250)
  const customers = useCustomers(debounced, open && !value)
  const box = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const close = (e: MouseEvent) => box.current && !box.current.contains(e.target as Node) && setOpen(false)
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  if (value) {
    return (
      <Field label="Cliente" error={error}>
        <div className="row">
          <span className="chip">
            {value.name} · {value.phone}
            <button type="button" aria-label="Cambiar cliente" onClick={() => onChange(null)}>
              ✕
            </button>
          </span>
        </div>
      </Field>
    )
  }

  if (creating) {
    return (
      <NewCustomerForm
        initialName={text}
        onCancel={() => setCreating(false)}
        onCreated={(customer) => {
          setCreating(false)
          onChange(customer)
        }}
      />
    )
  }

  return (
    <Field label="Cliente" error={error}>
      <div className="picker" ref={box}>
        <input
          type="search"
          value={text}
          placeholder="Buscar cliente por nombre o teléfono…"
          onFocus={() => setOpen(true)}
          onChange={(e) => {
            setText(e.target.value)
            setOpen(true)
          }}
        />
        {open && (
          <div className="picker-results">
            {customers.data?.map((c) => (
              <button
                type="button"
                key={c.id}
                onClick={() => {
                  onChange(c)
                  setOpen(false)
                }}
              >
                <strong>{c.name}</strong>
                <span className="muted">{c.phone}</span>
              </button>
            ))}
            {customers.data?.length === 0 && <div className="muted" style={{ padding: 12 }}>Sin resultados</div>}
            <button type="button" onClick={() => setCreating(true)}>
              <strong>+ Nuevo cliente{text.trim() ? ` «${text.trim()}»` : ''}</strong>
            </button>
          </div>
        )}
      </div>
    </Field>
  )
}

interface NewCustomerValues {
  name: string
  phone: string
}

function NewCustomerForm({
  initialName,
  onCancel,
  onCreated,
}: {
  initialName: string
  onCancel: () => void
  onCreated: (customer: Customer) => void
}) {
  const queryClient = useQueryClient()
  const [serverError, setServerError] = useState<string>()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<NewCustomerValues>({ defaultValues: { name: initialName, phone: '' } })

  async function submit(values: NewCustomerValues) {
    setServerError(undefined)
    try {
      const customer = await api<Customer>('/customers', {
        method: 'POST',
        body: { name: values.name.trim(), phone: values.phone.trim() },
      })
      queryClient.invalidateQueries({ queryKey: ['customers'] })
      onCreated(customer)
    } catch (error) {
      setServerError(applyServerErrors(error, setError, ['name', 'phone']))
    }
  }

  return (
    <div className="card" style={{ background: 'var(--brand-50)' }}>
      <h3 style={{ marginBottom: 10 }}>Nuevo cliente</h3>
      {serverError && <div className="alert alert-error">{serverError}</div>}
      <div className="form-grid cols-2">
        <Field label="Nombre" error={errors.name?.message}>
          <input
            {...register('name', { validate: (v) => v.trim().length > 0 || 'Ingresa el nombre del cliente' })}
            autoFocus
            maxLength={120}
          />
        </Field>
        <Field label="Teléfono (WhatsApp)" error={errors.phone?.message}>
          <input
            {...register('phone', {
              required: 'Ingresa el teléfono',
              pattern: { value: PHONE, message: 'El teléfono no es válido (solo números, 7 a 15 dígitos)' },
            })}
            inputMode="tel"
            placeholder="987 654 321"
          />
        </Field>
      </div>
      <div className="row" style={{ marginTop: 12 }}>
        <button type="button" className="btn btn-primary" disabled={isSubmitting} onClick={handleSubmit(submit)}>
          {isSubmitting ? 'Guardando…' : 'Guardar cliente'}
        </button>
        <button type="button" className="btn" onClick={onCancel}>
          Cancelar
        </button>
      </div>
    </div>
  )
}
