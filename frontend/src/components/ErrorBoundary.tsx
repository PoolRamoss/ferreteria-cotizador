import { Component, type ReactNode } from 'react'

interface State {
  failed: boolean
}

/** Evita la pantalla en blanco si un componente falla al renderizar. */
export class ErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { failed: false }

  static getDerivedStateFromError(): State {
    return { failed: true }
  }

  render() {
    if (!this.state.failed) return this.props.children
    return (
      <div className="login-page">
        <div className="card login-card" role="alert">
          <h1>Algo salió mal</h1>
          <p className="muted">La pantalla tuvo un error inesperado. Recarga la página para continuar.</p>
          <button className="btn btn-primary" onClick={() => window.location.reload()}>
            Recargar
          </button>
        </div>
      </div>
    )
  }
}
