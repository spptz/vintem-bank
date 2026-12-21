import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { useFoto } from '../auth/useFoto'
import { Avatar } from '../components/Avatar'
import { AvisosProvider } from '../avisos/AvisosProvider'
import { useAvisos } from '../avisos/useAvisos'
import { IconeExtrato, IconeInicio, IconeResumo, IconeEscudo, IconeSair, IconeSino, IconeTransferir } from '../components/Icones'
import { LimiteDeErro } from '../components/LimiteDeErro'
import { Logo } from '../components/Logo'
import { PuxarParaAtualizar } from '../components/PuxarParaAtualizar'

const itens = [
  { para: '/', rotulo: 'Início', Icone: IconeInicio },
  { para: '/extrato', rotulo: 'Extrato', Icone: IconeExtrato },
  { para: '/resumo', rotulo: 'Resumo', Icone: IconeResumo },
  { para: '/transferir', rotulo: 'Transferir', Icone: IconeTransferir },
  { para: '/notificacoes', rotulo: 'Notificações', Icone: IconeSino },
]

/**
 * Moldura das telas logadas: menu lateral no desktop, barra inferior no celular.
 * NavLink é um Link que sabe se aponta para a página atual (isActive),
 * o que usamos para destacar o item e para o aria-current dos leitores de tela.
 */
/** O AvisosProvider só existe aqui dentro: quem não está logado não tem por que checar notificações. */
export function LayoutApp() {
  return (
    <AvisosProvider>
      <PuxarParaAtualizar />
      <Moldura />
    </AvisosProvider>
  )
}

/** Ícone do menu com o número de não lidas por cima, quando é o item de avisos. */
function IconeDoItem({ para, Icone, className }: { para: string; Icone: (typeof itens)[number]['Icone']; className?: string }) {
  const { naoLidas } = useAvisos()
  const numero = para === '/notificacoes' && naoLidas > 0 ? (naoLidas > 99 ? '99+' : String(naoLidas)) : null
  return (
    <span className="relative">
      <Icone className={className} />
      {numero && (
        <span aria-hidden="true" className="absolute -top-1.5 left-3 min-w-4.5 rounded-full bg-erro px-1 text-center text-[11px] leading-4.5 font-semibold text-white">
          {numero}
        </span>
      )}
    </span>
  )
}

/** Para o leitor de tela: "Notificações, 2 não lidas". O número por cima do ícone é só visual. */
function RotuloDoItem({ para, rotulo }: { para: string; rotulo: string }) {
  const { naoLidas } = useAvisos()
  return (
    <>
      {rotulo}
      {para === '/notificacoes' && naoLidas > 0 && <span className="sr-only">, {naoLidas} {naoLidas === 1 ? 'não lida' : 'não lidas'}</span>}
    </>
  )
}

function Moldura() {
  const { estado, sair } = useAuth()
  const foto = useFoto()
  const { pathname } = useLocation()
  const [saindo, setSaindo] = useState(false)
  const nome = estado.fase === 'autenticado' ? estado.usuario.nome : ''
  const admin = estado.fase === 'autenticado' && estado.usuario.admin

  async function aoSair() {
    setSaindo(true)
    await sair()
  }

  return (
    <div className="min-h-dvh lg:flex">
      {/* Desktop: menu lateral */}
      <aside className="sticky top-0 hidden h-dvh w-64 shrink-0 flex-col bg-marinho px-5 py-7 text-white lg:flex">
        <Logo claro className="px-3" />
        <nav aria-label="Menu principal" className="mt-10 flex flex-col gap-1">
          {itens.map(({ para, rotulo, Icone }) => (
            <NavLink
              key={para}
              to={para}
              end
              className={({ isActive }) =>
                `flex h-11 items-center gap-3 rounded-lg px-3 font-medium transition-colors ${
                  isActive ? 'bg-white/10 text-white' : 'text-sobre-marinho hover:bg-white/5 hover:text-white'
                }`
              }
            >
              <IconeDoItem para={para} Icone={Icone} />
              <RotuloDoItem para={para} rotulo={rotulo} />
            </NavLink>
          ))}
          {admin && (
            // Sem `end`: continua destacado em /admin/contas/... e /admin/transacoes/...
            <NavLink
              to="/admin"
              className={({ isActive }) =>
                `mt-4 flex h-11 items-center gap-3 rounded-lg border border-white/10 px-3 font-medium transition-colors ${
                  isActive ? 'bg-white/10 text-white' : 'text-sobre-marinho hover:bg-white/5 hover:text-white'
                }`
              }
            >
              <IconeEscudo />
              Administração
            </NavLink>
          )}
        </nav>

        <div className="mt-auto border-t border-white/10 pt-5">
          {/* Sem `end`: continua destacado dentro de /perfil/dados, /perfil/seguranca... */}
          <NavLink
            to="/perfil"
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-lg px-3 py-2 transition-colors ${
                isActive ? 'bg-white/10' : 'hover:bg-white/5'
              }`
            }
          >
            <Avatar nome={nome} foto={foto} className="size-9 text-sm" />
            <span className="min-w-0">
              <span className="block truncate text-sm font-medium" title={nome}>
                {nome}
              </span>
              <span className="block text-xs text-sobre-marinho">Meu perfil</span>
            </span>
          </NavLink>
          <button
            type="button"
            onClick={aoSair}
            disabled={saindo}
            className="mt-2 flex h-11 w-full items-center gap-3 rounded-lg px-3 font-medium text-sobre-marinho transition-colors hover:bg-white/5 hover:text-white disabled:opacity-60"
          >
            <IconeSair />
            {saindo ? 'Saindo…' : 'Sair'}
          </button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col pb-[calc(5rem+env(safe-area-inset-bottom))] lg:px-10 lg:py-8 lg:pb-8">
        <div className="mx-auto w-full max-w-4xl flex-1">
          {/* O menu fica de fora: se uma tela quebrar, dá para ir para outra. A key limpa o erro ao trocar. */}
          <LimiteDeErro key={pathname}>
            <Outlet />
          </LimiteDeErro>
        </div>
        <p className="mx-auto mt-10 w-full max-w-4xl px-5 text-xs text-tinta-suave sm:px-8 lg:px-0">
          Vintém Bank, projeto de estudo. Todos os dados são fictícios.
        </p>
      </div>

      {/* Celular: barra inferior */}
      <nav
        aria-label="Menu principal"
        className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-5 border-t border-borda bg-white pr-[env(safe-area-inset-right)] pb-[env(safe-area-inset-bottom)] pl-[env(safe-area-inset-left)] lg:hidden"
      >
        {itens.map(({ para, rotulo, Icone }) => (
          <NavLink
            key={para}
            to={para}
            end
            className={({ isActive }) =>
              `flex h-16 min-w-0 flex-col items-center justify-center gap-1 text-[11px] font-medium tracking-tight min-[360px]:text-xs min-[360px]:tracking-normal ${
                isActive ? 'text-azul' : 'text-tinta-suave'
              }`
            }
          >
            <IconeDoItem para={para} Icone={Icone} className="size-6" />
            <RotuloDoItem para={para} rotulo={rotulo} />
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
