import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const links = [
  { to: '/', label: 'Panel', icon: '▦', end: true },
  { to: '/productos', label: 'Productos', icon: '▣' },
  { to: '/stock', label: 'Stock', icon: '⇅' },
  { to: '/cotizaciones', label: 'Cotizaciones', icon: '✎' },
]

export function Logo() {
  return (
    <svg className="logo" viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="14" fill="#1f3a5f" />
      <polygon points="32,12 49,22 49,42 32,52 15,42 15,22" fill="#f28c28" />
      <circle cx="32" cy="32" r="8" fill="#1f3a5f" />
    </svg>
  )
}

export function Layout() {
  const { user, logout } = useAuth()
  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <Logo />
          <div>
            <strong>Ferretería</strong>
            <span>Cotizador y stock</span>
          </div>
        </div>
        <nav className="nav" aria-label="Principal">
          {links.map((l) => (
            <NavLink key={l.to} to={l.to} end={l.end} className={({ isActive }) => (isActive ? 'active' : '')}>
              <span aria-hidden="true">{l.icon}</span>
              {l.label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <span className="muted">{user?.name}</span>
          <button className="btn btn-ghost btn-sm" onClick={logout}>
            Cerrar sesión
          </button>
        </div>
      </aside>

      <div className="content">
        <header className="topbar">
          <div className="brand">
            <Logo />
            <strong>Ferretería</strong>
          </div>
          <button className="btn btn-ghost btn-sm" onClick={logout}>
            Salir
          </button>
        </header>
        <main className="main">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
