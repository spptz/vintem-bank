import { BrowserRouter, Route, Routes } from 'react-router'
import { AuthProvider } from './auth/AuthProvider'
import { RotaProtegida, SomenteVisitante } from './auth/Guardas'
import { LayoutAcesso } from './layouts/LayoutAcesso'
import { LayoutApp } from './layouts/LayoutApp'
import { Cadastro } from './pages/Cadastro'
import { Comprovante } from './pages/Comprovante'
import { EmBreve } from './pages/EmBreve'
import { Entrar } from './pages/Entrar'
import { Extrato } from './pages/Extrato'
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
            <Route element={<LayoutApp />}>
              <Route path="/" element={<Inicio />} />
              <Route path="/extrato" element={<Extrato />} />
              <Route path="/comprovantes/:id" element={<Comprovante />} />
              <Route path="/transferir" element={<EmBreve titulo="Transferir" />} />
            </Route>
          </Route>

          <Route path="*" element={<NaoEncontrada />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
