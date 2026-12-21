import { BrowserRouter, Route, Routes } from 'react-router'
import { AuthProvider } from './auth/AuthProvider'
import { FotoProvider } from './auth/FotoProvider'
import { RotaProtegida, SomenteAdmin, SomenteVisitante } from './auth/Guardas'
import { LayoutAcesso } from './layouts/LayoutAcesso'
import { LayoutApp } from './layouts/LayoutApp'
import { Cadastro } from './pages/Cadastro'
import { AdminConta } from './pages/admin/AdminConta'
import { AdminContas } from './pages/admin/AdminContas'
import { AdminRegistro } from './pages/admin/AdminRegistro'
import { AdminTransacao } from './pages/admin/AdminTransacao'
import { Avisos } from './pages/Avisos'
import { Comprovante } from './pages/Comprovante'
import { Entrar } from './pages/Entrar'
import { Extrato } from './pages/Extrato'
import { Inicio } from './pages/Inicio'
import { Movimentar } from './pages/Movimentar'
import { NaoEncontrada } from './pages/NaoEncontrada'
import { Resumo } from './pages/Resumo'
import { DadosPessoais } from './pages/perfil/DadosPessoais'
import { Perfil } from './pages/perfil/Perfil'
import { PixELimites } from './pages/perfil/PixELimites'
import { Privacidade } from './pages/perfil/Privacidade'
import { Seguranca } from './pages/perfil/Seguranca'

/**
 * Mapa de rotas. Rotas sem `path` são "de layout": envolvem as filhas
 * e as exibem no lugar do <Outlet />. Assim cada guarda vale para um grupo inteiro.
 */
export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <FotoProvider>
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
                <Route path="/resumo" element={<Resumo />} />
                <Route path="/notificacoes" element={<Avisos />} />
                <Route path="/comprovantes/:id" element={<Comprovante />} />
                <Route path="/transferir" element={<Movimentar />} />
                <Route path="/perfil" element={<Perfil />} />
                <Route path="/perfil/dados" element={<DadosPessoais />} />
                <Route path="/perfil/pix" element={<PixELimites />} />
                <Route path="/perfil/seguranca" element={<Seguranca />} />
                <Route path="/perfil/privacidade" element={<Privacidade />} />
                <Route element={<SomenteAdmin />}>
                  <Route path="/admin" element={<AdminContas />} />
                  <Route path="/admin/contas/:numero" element={<AdminConta />} />
                  <Route path="/admin/transacoes/:id" element={<AdminTransacao />} />
                  <Route path="/admin/registro" element={<AdminRegistro />} />
                </Route>
              </Route>
            </Route>

            <Route path="*" element={<NaoEncontrada />} />
          </Routes>
        </FotoProvider>
      </AuthProvider>
    </BrowserRouter>
  )
}
