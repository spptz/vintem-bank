import { BrowserRouter, Route, Routes } from 'react-router'
import { AuthProvider } from './auth/AuthProvider'
import { RotaProtegida, SomenteVisitante } from './auth/Guardas'
import { LayoutAcesso } from './layouts/LayoutAcesso'
import { Cadastro } from './pages/Cadastro'
import { Entrar } from './pages/Entrar'
import { Inicio } from './pages/Inicio'
import { NaoEncontrada } from './pages/NaoEncontrada'

/**
 * Mapa de rotas. Rotas sem `path` são "de layout": envolvem as filhas
 * e as exibem no lugar do <Outlet />. Assim cada guarda vale para um grupo inteiro.
 */
export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route element={<SomenteVisitante />}>
            <Route element={<LayoutAcesso />}>
              <Route path="/entrar" element={<Entrar />} />
              <Route path="/cadastro" element={<Cadastro />} />
            </Route>
          </Route>

          <Route element={<RotaProtegida />}>
            <Route path="/" element={<Inicio />} />
          </Route>

          <Route path="*" element={<NaoEncontrada />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
