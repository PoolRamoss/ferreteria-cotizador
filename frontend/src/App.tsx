import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import { Layout } from './components/Layout'
import { Spinner } from './components/ui'
import { Login } from './pages/Login'
import { Placeholder } from './pages/Placeholder'
import { Products } from './pages/Products'
import { Stock } from './pages/Stock'

function Protected() {
  const { user, loading } = useAuth()
  if (loading) return <Spinner label="Cargando sesión…" />
  if (!user) return <Navigate to="/login" replace />
  return <Layout />
}

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route element={<Protected />}>
          <Route index element={<Placeholder title="Panel" />} />
          <Route path="productos" element={<Products />} />
          <Route path="stock" element={<Stock />} />
          <Route path="cotizaciones" element={<Placeholder title="Cotizaciones" />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
