const TOKEN_KEY = 'ferre.token'

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
    public fieldErrors: Record<string, string> = {},
  ) {
    super(message)
  }
}

let onUnauthorized: (() => void) | null = null

export const setUnauthorizedHandler = (fn: (() => void) | null) => {
  onUnauthorized = fn
}
export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token: string | null) =>
  token ? localStorage.setItem(TOKEN_KEY, token) : localStorage.removeItem(TOKEN_KEY)

type Params = Record<string, string | number | boolean | undefined | null>

interface Options {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  params?: Params
  signal?: AbortSignal
}

function buildUrl(path: string, params?: Params) {
  const url = new URL(`/api${path}`, window.location.origin)
  if (params) {
    for (const [key, value] of Object.entries(params)) {
      if (value === undefined || value === null || value === '' || value === false) continue
      url.searchParams.set(key, String(value))
    }
  }
  return url.pathname + url.search
}

async function send(path: string, { method = 'GET', body, params, signal }: Options) {
  const headers: Record<string, string> = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
    })
  } catch (error) {
    if ((error as Error).name === 'AbortError') throw error
    throw new ApiError(0, 'No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.')
  }

  if (!response.ok) {
    if (response.status === 401 && path !== '/auth/login') onUnauthorized?.()
    throw await toApiError(response)
  }
  return response
}

async function toApiError(response: Response) {
  let message = 'Ocurrió un error inesperado. Inténtalo nuevamente.'
  let fieldErrors: Record<string, string> = {}
  try {
    const data = await response.json()
    if (typeof data.detail === 'string') message = data.detail
    if (data.errors && typeof data.errors === 'object') fieldErrors = data.errors
  } catch {
    /* respuesta sin cuerpo JSON */
  }
  return new ApiError(response.status, message, fieldErrors)
}

export async function api<T>(path: string, options: Options = {}): Promise<T> {
  const response = await send(path, options)
  if (response.status === 204) return undefined as T
  return (await response.json()) as T
}

/** Descarga un archivo autenticado (PDF) y lo guarda con el nombre que indica el servidor. */
export async function downloadFile(path: string, fallbackName: string) {
  const response = await send(path, {})
  const disposition = response.headers.get('Content-Disposition') ?? ''
  const match = /filename="?([^";]+)"?/i.exec(disposition)
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = match?.[1] ?? fallbackName
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
