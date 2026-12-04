import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import { Layout } from './components/Layout'
import { Spinner } from './components/ui'
import { Login } from './pages/Login'
import { Placeholder } from './pages/Placeholder'
import { Products } from './pages/Products'
import { QuotationDetailPage } from './pages/QuotationDetailPage'
import { QuotationEditor } from './pages/QuotationEditor'
import { Quotations } from './pages/Quotations'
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
          <Route path="cotizaciones" element={<Quotations />} />
          <Route path="cotizaciones/nueva" element={<QuotationEditor />} />
          <Route path="cotizaciones/:id" element={<QuotationDetailPage />} />
          <Route path="cotizaciones/:id/editar" element={<QuotationEditor />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
