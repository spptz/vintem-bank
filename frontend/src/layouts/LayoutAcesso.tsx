import { Outlet } from 'react-router'
import { Logo } from '../components/Logo'

/**
 * Moldura das telas de login e cadastro. No desktop, painel marinho à
 * esquerda; no celular, só uma faixa com a marca. <Outlet /> é onde a
 * rota filha (Entrar ou Cadastro) aparece.
 */
export function LayoutAcesso() {
  return (
    <div className="flex min-h-dvh flex-col lg:flex-row">
      <aside className="relative overflow-hidden bg-marinho text-white lg:flex lg:w-[44%] lg:flex-col lg:justify-between lg:p-12 xl:p-16">
        <div className="px-6 py-5 lg:p-0">
          <Logo claro />
        </div>

        <div className="relative z-10 hidden max-w-md lg:block">
          <h1 className="text-4xl leading-tight font-semibold xl:text-5xl">
            Seu dinheiro,
            <br />
            sem mistério.
          </h1>
          <p className="mt-4 text-lg text-sobre-marinho">
            Saldo, extrato e transferências num só lugar, com cada centavo explicado.
          </p>
          <IlustracaoDeLancamentos />
        </div>

        <p className="relative z-10 hidden text-sm text-sobre-marinho lg:block">
          Vintém Bank, projeto de estudo. Todos os dados são fictícios.
        </p>

        {/* Círculos decorativos que lembram uma moeda */}
        <div aria-hidden="true" className="pointer-events-none absolute -right-24 -bottom-24 hidden size-96 rounded-full border-[40px] border-white/[0.04] lg:block" />
        <div aria-hidden="true" className="pointer-events-none absolute -right-8 -bottom-8 hidden size-56 rounded-full border border-cobre/30 lg:block" />
      </aside>

      <main className="flex flex-1 items-start justify-center px-5 py-10 sm:items-center sm:px-6 lg:py-12">
        <div className="w-full max-w-[420px]">
          <Outlet />
        </div>
      </main>

      <p className="px-6 pb-6 text-center text-xs text-tinta-suave lg:hidden">
        Vintém Bank, projeto de estudo. Todos os dados são fictícios.
      </p>
    </div>
  )
}

/** Cartão ilustrativo (decorativo, sem dados reais). */
function IlustracaoDeLancamentos() {
  const itens = [
    { titulo: 'Depósito', valor: '+ R$ 500,00', entrada: true },
    { titulo: 'Transferência enviada', valor: '− R$ 150,00', entrada: false },
  ]
  return (
    <div aria-hidden="true" className="mt-10 rounded-xl border border-white/10 bg-white/[0.06] p-5 backdrop-blur-sm">
      <p className="text-sm text-sobre-marinho">Saldo disponível</p>
      <p className="mt-1 font-titulo text-3xl font-semibold tabular-nums">R$ 2.480,00</p>
      <ul className="mt-5 divide-y divide-white/10">
        {itens.map((item) => (
          <li key={item.titulo} className="flex items-center justify-between py-3 text-sm">
            <span className="text-sobre-marinho">{item.titulo}</span>
            <span className={`font-semibold tabular-nums ${item.entrada ? 'text-[#5fd3a0]' : 'text-white'}`}>
              {item.valor}
            </span>
          </li>
        ))}
      </ul>
    </div>
  )
}
