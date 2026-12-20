import { Link, useLocation } from 'react-router'
import type { ItemDoExtrato } from '../api/tipos'
import { CATEGORIAS } from '../util/categorias'
import { formatarMoeda, formatarMovimento } from '../util/formato'
import { IconeEntrada, IconeSaida } from './Icones'

interface LinhaDeLancamentoProps {
  item: ItemDoExtrato
  /** Texto abaixo da descrição (ex.: "Hoje, 14:32" ou só "14:32"). */
  detalhe: string
  oculto: boolean
  /** Mostra o saldo logo depois do lançamento (no extrato). */
  mostrarSaldo?: boolean
}

/** Um lançamento; tocar nele abre o comprovante da transação. */
export function LinhaDeLancamento({ item, detalhe, oculto, mostrarSaldo = false }: LinhaDeLancamentoProps) {
  const location = useLocation()
  const entrada = item.tipo === 'CREDITO'

  return (
    <li>
      <Link
        to={`/comprovantes/${item.transacaoId}`}
        // Guardamos de onde viemos, para o "Voltar" do comprovante devolver ao mesmo lugar (com filtros).
        state={{ de: location }}
        className="-mx-2 flex items-center gap-3 rounded-lg px-2 py-3.5 transition-colors hover:bg-fundo"
      >
        <span
          className={`grid size-10 shrink-0 place-items-center rounded-full ${
            entrada ? 'bg-verde/10 text-verde' : 'bg-fundo text-tinta-suave'
          }`}
        >
          {entrada ? <IconeEntrada /> : <IconeSaida />}
        </span>
        <span className="min-w-0 flex-1">
          <span className="block truncate font-medium">
            {item.contraparte ? (
              <>
                {/* Na tela estreita, "Transferência enviada para..." cortaria justo o nome da pessoa. */}
                <span className="sm:hidden">
                  {entrada ? 'De' : 'Para'} {item.contraparte.nome}
                </span>
                <span className="hidden sm:inline">{item.descricao}</span>
              </>
            ) : (
              item.descricao
            )}
          </span>
          <span className="block text-sm text-tinta-suave">
            {detalhe}
            {item.categoria && item.categoria !== 'OUTROS' && ` · ${CATEGORIAS[item.categoria].nome}`}
          </span>
          {item.comentario && (
            <span className="mt-0.5 block truncate text-sm text-tinta-suave italic">“{item.comentario}”</span>
          )}
        </span>
        <span className="shrink-0 text-right">
          <span className={`block font-semibold tabular-nums ${entrada ? 'text-verde' : 'text-tinta'}`}>
            {oculto ? '••••' : formatarMovimento(item.valor, entrada)}
          </span>
          {mostrarSaldo && (
            <span className="block text-xs text-tinta-suave tabular-nums">
              Saldo {oculto ? '••••' : formatarMoeda(item.saldoApos)}
            </span>
          )}
        </span>
      </Link>
    </li>
  )
}
