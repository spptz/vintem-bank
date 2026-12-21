import { useCallback, useState } from 'react'
import { useParams } from 'react-router'
import type { AdminContaDetalhe, ExtratoResponse } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { LinhaDeLancamento } from '../../components/LinhaDeLancamento'
import { Spinner } from '../../components/Spinner'
import { useDados } from '../../hooks/useDados'
import { formatarDataHora, formatarMoeda } from '../../util/formato'
import { AcaoComMotivo, LinhaDeAcao, Paginas, Situacao } from './comum'

/** /admin/contas/:numero — a conta, o bloqueio, o histórico e o extrato dela. */
export function AdminConta() {
  const { numero } = useParams()
  const { estado, requisitarAutenticado } = useAuth()
  const [pagina, setPagina] = useState(1)

  const buscarConta = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<AdminContaDetalhe>(`/admin/contas/${numero}`, { signal: sinal }),
    [requisitarAutenticado, numero],
  )
  // Últimos 90 dias. Cada página aberta fica no registro, como "viu o extrato".
  const buscarExtrato = useCallback(
    (sinal: AbortSignal) =>
      requisitarAutenticado<ExtratoResponse>(`/admin/contas/${numero}/extrato?pagina=${pagina}&inicio=${noventaDiasAtras()}`, {
        signal: sinal,
      }),
    [requisitarAutenticado, numero, pagina],
  )
  const detalhe = useDados(buscarConta)
  const extrato = useDados(buscarExtrato)

  async function mudarBloqueio(metodo: 'POST' | 'DELETE', motivo: string) {
    await requisitarAutenticado(`/admin/contas/${numero}/bloqueio`, { method: metodo, corpo: { motivo } })
    detalhe.recarregar()
  }

  const conta = detalhe.dados?.conta
  const ehAPropria = estado.fase === 'autenticado' && conta?.numero === estado.conta.numero

  return (
    <div className="mx-auto max-w-3xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Conta" voltarPara="/admin" />

      {detalhe.erro && !conta ? (
        <div className="mt-6">
          <Alerta>{detalhe.erro}</Alerta>
        </div>
      ) : !conta ? (
        <div className="flex justify-center py-16 text-azul" role="status">
          <Spinner className="size-6" />
          <span className="sr-only">Carregando conta…</span>
        </div>
      ) : (
        <div className="mt-6 space-y-5">
          <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-xl font-semibold">{conta.nome}</h2>
              <Situacao status={conta.status} />
              {conta.admin && <span className="text-xs font-semibold text-cobre-escuro">admin</span>}
            </div>
            <dl className="mt-4 grid gap-x-6 gap-y-2 text-sm sm:grid-cols-2">
              <Dado rotulo="Agência e conta" valor={`${conta.agencia} · ${conta.numero}`} />
              <Dado rotulo="CPF" valor={conta.cpfMascarado} />
              <Dado rotulo="E-mail" valor={conta.email} />
              <Dado rotulo="Cliente desde" valor={formatarDataHora(conta.clienteDesde)} />
              <Dado rotulo="Saldo" valor={formatarMoeda(conta.saldo)} />
            </dl>

            <div className="mt-5 border-t border-borda pt-5">
              {conta.status === 'ATIVA' && !ehAPropria && (
                <AcaoComMotivo
                  rotulo="Bloquear conta"
                  explicacao="A pessoa continua entrando e vendo o saldo, mas não envia nem recebe dinheiro. Ela recebe um aviso."
                  confirmar="Confirmar bloqueio"
                  perigo
                  aoConfirmar={(motivo) => mudarBloqueio('POST', motivo)}
                />
              )}
              {conta.status === 'BLOQUEADA' && (
                <AcaoComMotivo
                  rotulo="Desbloquear conta"
                  explicacao="A conta volta a movimentar dinheiro. A pessoa recebe um aviso."
                  confirmar="Confirmar desbloqueio"
                  aoConfirmar={(motivo) => mudarBloqueio('DELETE', motivo)}
                />
              )}
              {ehAPropria && <p className="text-sm text-tinta-suave">Esta é a sua conta: você não pode bloqueá-la.</p>}
              {conta.status === 'ENCERRADA' && <p className="text-sm text-tinta-suave">Conta encerrada pelo titular.</p>}
            </div>
          </section>

          {detalhe.dados!.historico.length > 0 && (
            <section className="rounded-xl border border-borda bg-white px-5 pt-4 pb-1 sm:px-6">
              <h2 className="text-lg font-semibold">Histórico de administração</h2>
              <ul className="divide-y divide-borda">
                {detalhe.dados!.historico.map((acao) => (
                  <LinhaDeAcao key={acao.id} acao={acao} semConta />
                ))}
              </ul>
            </section>
          )}

          <section className="rounded-xl border border-borda bg-white px-5 pt-4 pb-2 sm:px-6" aria-busy={extrato.carregando}>
            <h2 className="text-lg font-semibold">Extrato dos últimos 90 dias</h2>
            <p className="text-sm text-tinta-suave">Toque num lançamento para ver o comprovante e, se for o caso, estornar.</p>
            {extrato.erro && <Alerta>{extrato.erro}</Alerta>}
            {extrato.dados && extrato.dados.itens.length === 0 && <p className="py-6 text-sm text-tinta-suave">Nenhum lançamento.</p>}
            <ul className={`divide-y divide-borda ${extrato.carregando ? 'opacity-50' : ''}`}>
              {extrato.dados?.itens.map((item) => (
                <LinhaDeLancamento
                  key={item.lancamentoId}
                  item={item}
                  detalhe={formatarDataHora(item.dataHora)}
                  oculto={false}
                  mostrarSaldo
                  link={`/admin/transacoes/${item.transacaoId}`}
                />
              ))}
            </ul>
            {extrato.dados && <Paginas pagina={pagina} total={extrato.dados.totalPaginas} irPara={setPagina} />}
          </section>
        </div>
      )}
    </div>
  )
}

function Dado({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div className="min-w-0">
      <dt className="text-tinta-suave">{rotulo}</dt>
      <dd className="font-medium break-words tabular-nums">{valor}</dd>
    </div>
  )
}

function noventaDiasAtras(): string {
  const data = new Date(Date.now() - 89 * 24 * 60 * 60 * 1000)
  return data.toISOString().slice(0, 10)
}
