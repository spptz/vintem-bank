import { Link, useSearchParams } from 'react-router'
import { Depositar } from './Depositar'
import { Transferir } from './Transferir'

/**
 * /transferir: duas abas, Transferir e Depositar. A aba fica na URL
 * (?aba=depositar), então a tela inicial pode mandar direto para o depósito.
 */
export function Movimentar() {
  const [params] = useSearchParams()
  const deposito = params.get('aba') === 'depositar'

  return (
    <div className="mx-auto max-w-lg px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <h1 className="text-3xl font-semibold">{deposito ? 'Depositar' : 'Transferir'}</h1>

      <nav aria-label="Tipo de operação" className="mt-5 grid grid-cols-2 rounded-lg bg-borda/60 p-1">
        <Aba para="/transferir" ativa={!deposito}>
          Transferir
        </Aba>
        <Aba para="/transferir?aba=depositar" ativa={deposito}>
          Depositar
        </Aba>
      </nav>

      {/* key: trocar de aba monta o formulário do zero, sem restos da outra operação. */}
      <div className="mt-6">{deposito ? <Depositar key="depositar" /> : <Transferir key="transferir" />}</div>
    </div>
  )
}

function Aba({ para, ativa, children }: { para: string; ativa: boolean; children: string }) {
  return (
    <Link
      to={para}
      replace
      aria-current={ativa ? 'page' : undefined}
      className={`flex h-10 items-center justify-center rounded-md text-sm font-semibold transition-colors ${
        ativa ? 'bg-white text-tinta shadow-sm' : 'text-tinta-suave hover:text-tinta'
      }`}
    >
      {children}
    </Link>
  )
}
