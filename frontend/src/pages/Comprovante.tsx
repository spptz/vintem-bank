import { useCallback } from 'react'
import { Link, useLocation, useParams, type Location } from 'react-router'
import type { Comprovante as TipoComprovante } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Botao } from '../components/Botao'
import { CartaoComprovante } from '../components/CartaoComprovante'
import { EscolherCategoria } from '../components/EscolherCategoria'
import { Spinner } from '../components/Spinner'
import { useDados } from '../hooks/useDados'

/** /comprovantes/:id — reabre o comprovante de uma transação. */
export function Comprovante() {
  // useParams lê os pedaços variáveis da URL, como o @PathVariable do Spring.
  const { id } = useParams()
  const location = useLocation()
  const { requisitarAutenticado } = useAuth()

  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<TipoComprovante>(`/transacoes/${id}`, { signal: sinal }),
    [requisitarAutenticado, id],
  )
  const { dados, erro, statusDoErro, carregando, recarregar } = useDados(buscar)

  // Volta para onde a pessoa estava (ex.: o extrato com o mesmo filtro e página).
  const de = (location.state as { de?: Location } | null)?.de
  const voltarPara = de ? de.pathname + de.search : '/extrato'

  return (
    <div className="mx-auto max-w-lg px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <div className="flex items-center justify-between">
        <h1 className="text-3xl font-semibold">Comprovante</h1>
        <Link to={voltarPara} className="text-sm font-semibold text-azul hover:underline">
          Voltar
        </Link>
      </div>

      <div className="mt-6">
        {carregando && !dados ? (
          <div className="flex justify-center py-16 text-azul" role="status">
            <Spinner className="size-6" />
            <span className="sr-only">Carregando comprovante…</span>
          </div>
        ) : erro ? (
          <div className="rounded-xl border border-borda bg-white p-8 text-center">
            <p className="font-medium">{erro}</p>
            {statusDoErro === 404 ? (
              // Não existe ou não é sua: tentar de novo não muda nada.
              <Link to="/extrato" className="mt-4 inline-block font-semibold text-azul hover:underline">
                Ir para o extrato
              </Link>
            ) : (
              <Botao variante="secundario" onClick={recarregar} className="mt-4">
                Tentar de novo
              </Botao>
            )}
          </div>
        ) : dados ? (
          <div className="space-y-4">
            <CartaoComprovante comprovante={dados} />
            {dados.tipo === 'TRANSFERENCIA' && dados.categoria && (
              <EscolherCategoria transacaoId={dados.transacaoId} inicial={dados.categoria} />
            )}
          </div>
        ) : null}
      </div>
    </div>
  )
}
