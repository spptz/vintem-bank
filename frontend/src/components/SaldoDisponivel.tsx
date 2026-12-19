import type { ReactNode } from 'react'
import type { Conta } from '../api/tipos'
import { formatarMoeda } from '../util/formato'

interface SaldoDisponivelProps {
  conta?: Conta
  carregando: boolean
  /** Ação ao lado do saldo (ex.: "Transferir tudo"). */
  acao?: ReactNode
}

/** Faixa "Saldo disponível" mostrada acima dos formulários de dinheiro. */
export function SaldoDisponivel({ conta, carregando, acao }: SaldoDisponivelProps) {
  return (
    <div className="flex items-center justify-between gap-3 rounded-xl bg-azul-claro px-4 py-3 text-sm">
      {/* No celular, o valor fica embaixo do rótulo, para sobrar espaço para a ação. */}
      <span className="flex flex-1 flex-col justify-between gap-x-3 sm:flex-row">
        <span className="text-tinta-suave">Saldo disponível</span>
        {conta ? (
          <span className="font-semibold tabular-nums">{formatarMoeda(conta.saldo)}</span>
        ) : carregando ? (
          <span className="h-4 w-24 animate-pulse rounded bg-white/70" role="status" aria-label="Carregando saldo" />
        ) : (
          <span className="text-tinta-suave">indisponível</span>
        )}
      </span>
      {acao && <span className="shrink-0">{acao}</span>}
    </div>
  )
}
