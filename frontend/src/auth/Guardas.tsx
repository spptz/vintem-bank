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

/**
 * Telas de administração. Para quem não é administrador, a página "não existe", como na API (que responde 404).
 * Esconder a tela é só conforto: quem protege de verdade é a API, que confere o papel a cada pedido.
 */
export function SomenteAdmin() {
  const { estado } = useAuth()
  if (estado.fase === 'autenticado' && estado.usuario.admin) return <Outlet />
  return (
    <div className="px-5 pt-16 text-center sm:px-8 lg:px-0">
      <h1 className="text-2xl font-semibold">Página não encontrada</h1>
      <p className="mt-2 text-tinta-suave">O endereço pode ter mudado ou nunca ter existido.</p>
    </div>
  )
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
