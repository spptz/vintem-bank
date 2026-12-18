import { Navigate, Outlet, useLocation, type Location } from 'react-router'
import { TelaDeCarregamento } from '../components/TelaDeCarregamento'
import { useAuth } from './useAuth'

/** Só deixa passar quem está logado; os outros vão para /entrar. */
export function RotaProtegida() {
  const { estado } = useAuth()
  const location = useLocation()

  if (estado.fase === 'verificando') return <TelaDeCarregamento />
  if (estado.fase === 'anonimo') {
    // Guardamos de onde a pessoa veio para devolvê-la lá depois do login.
    return <Navigate to="/entrar" replace state={{ de: location }} />
  }
  return <Outlet />
}

/** Telas de login e cadastro: quem já está logado segue direto para o app. */
export function SomenteVisitante() {
  const { estado } = useAuth()
  const location = useLocation()

  if (estado.fase === 'verificando') return <TelaDeCarregamento />
  if (estado.fase === 'autenticado') {
    const de = (location.state as { de?: Location } | null)?.de
    const destino = de ? de.pathname + de.search : '/'
    return <Navigate to={destino} replace />
  }
  return <Outlet />
}
