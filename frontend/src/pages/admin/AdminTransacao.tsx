import { useCallback, useState } from 'react'
import { Link, useLocation, useNavigate, useParams, type Location } from 'react-router'
import type { Comprovante } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { CartaoComprovante } from '../../components/CartaoComprovante'
import { Spinner } from '../../components/Spinner'
import { useDados } from '../../hooks/useDados'
import { novaChaveDeIdempotencia } from '../../util/conta'
import { formatarMoeda } from '../../util/formato'
import { AcaoComMotivo } from './comum'

/** /admin/transacoes/:id — o comprovante de qualquer transação e, numa transferência, o estorno. */
export function AdminTransacao() {
  const { id } = useParams()
  const navegar = useNavigate()
  const location = useLocation()
  // Volta para onde a pessoa estava (o extrato de uma conta, o registro); sem isso, para a busca.
  const de = (location.state as { de?: Location } | null)?.de
  const { requisitarAutenticado } = useAuth()
  // Uma chave por tela: se o envio falhar e a pessoa tentar de novo, é o mesmo estorno, nunca dois.
  const [chave] = useState(novaChaveDeIdempotencia)

  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Comprovante>(`/admin/transacoes/${id}`, { signal: sinal }),
    [requisitarAutenticado, id],
  )
  const { dados, erro } = useDados(buscar)

  async function estornar(motivo: string) {
    const estorno = await requisitarAutenticado<Comprovante>(`/admin/transacoes/${id}/estorno`, {
      method: 'POST',
      corpo: { motivo },
      headers: { 'Idempotency-Key': chave },
    })
    navegar(`/admin/transacoes/${estorno.transacaoId}`)
  }

  return (
    <div className="mx-auto max-w-lg px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Transação" voltarPara={de ? de.pathname + de.search : '/admin'} />

      {erro && !dados ? (
        <div className="mt-6">
          <Alerta>{erro}</Alerta>
        </div>
      ) : !dados ? (
        <div className="flex justify-center py-16 text-azul" role="status">
          <Spinner className="size-6" />
          <span className="sr-only">Carregando…</span>
        </div>
      ) : (
        <div className="mt-6 space-y-4">
          <CartaoComprovante comprovante={dados} />

          {dados.tipo !== 'DEPOSITO' && (
            <nav aria-label="Contas" className="flex flex-wrap gap-x-5 gap-y-1 text-sm">
              <Link to={`/admin/contas/${dados.origem.conta}`} className="font-semibold text-azul hover:underline">
                Conta de {dados.origem.nome}
              </Link>
              <Link to={`/admin/contas/${dados.destino.conta}`} className="font-semibold text-azul hover:underline">
                Conta de {dados.destino.nome}
              </Link>
              {dados.estornoDe && (
                <Link to={`/admin/transacoes/${dados.estornoDe}`} className="font-semibold text-azul hover:underline">
                  Transferência original
                </Link>
              )}
              {dados.estorno && (
                <Link to={`/admin/transacoes/${dados.estorno.transacaoId}`} className="font-semibold text-azul hover:underline">
                  Ver o estorno
                </Link>
              )}
            </nav>
          )}

          {dados.tipo === 'TRANSFERENCIA' && !dados.estorno && (
            <section className="rounded-xl border border-borda bg-white p-5">
              <h2 className="text-lg font-semibold">Estornar</h2>
              <p className="mt-1 mb-3 text-sm text-tinta-suave">
                Devolve {formatarMoeda(dados.valor)} de {dados.destino.nome} para {dados.origem.nome}, numa transação nova.
                A original continua no histórico. Só dá para estornar uma vez.
              </p>
              <AcaoComMotivo
                rotulo="Estornar esta transferência"
                explicacao={`${formatarMoeda(dados.valor)} vão sair da conta de ${dados.destino.nome} e voltar para ${dados.origem.nome}. Os dois recebem um aviso.`}
                confirmar="Confirmar estorno"
                perigo
                aoConfirmar={estornar}
              />
            </section>
          )}
        </div>
      )}
    </div>
  )
}
