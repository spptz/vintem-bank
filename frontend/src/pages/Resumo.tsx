import { useCallback, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import type { MesDoResumo, Resumo as DadosDoResumo, SaldoNoDia } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Botao } from '../components/Botao'
import { GraficoDeCategorias } from '../components/GraficoDeCategorias'
import { GraficoDoSaldo } from '../components/GraficoDoSaldo'
import { GraficoPorMes } from '../components/GraficoPorMes'
import { IconeOlho, IconeOlhoFechado } from '../components/Icones'
import { Spinner } from '../components/Spinner'
import { useDados } from '../hooks/useDados'
import { useSaldoOculto } from '../hooks/useSaldoOculto'
import { diaEmBrasilia, formatarDiaCurto, formatarMes, formatarMoeda, formatarMovimento } from '../util/formato'

const OCULTO = 'R$ ••••'

/** Um mês ("2026-12") ou um ano inteiro ("2026"). Mora na URL, como o filtro do extrato. */
type Periodo = { mes: string; ano?: undefined } | { ano: string; mes?: undefined }

function lerPeriodo(params: URLSearchParams, mesAtual: string): Periodo {
  const ano = params.get('ano')
  if (ano && /^\d{4}$/.test(ano)) return { ano }
  const mes = params.get('mes')
  return { mes: mes && /^\d{4}-\d{2}$/.test(mes) ? mes : mesAtual }
}

export function Resumo() {
  const { requisitarAutenticado } = useAuth()
  const [oculto, setOculto] = useSaldoOculto()
  const [params, setParams] = useSearchParams()
  const mesAtual = diaEmBrasilia().slice(0, 7)
  const { mes, ano } = lerPeriodo(params, mesAtual)

  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<DadosDoResumo>(ano ? `/resumo?ano=${ano}` : `/resumo?mes=${mes}`, { signal: sinal }),
    [requisitarAutenticado, mes, ano],
  )
  const { dados, erro, carregando, recarregar } = useDados(buscar)

  function escolher(periodo: Periodo) {
    // O mês atual é o padrão: a URL fica limpa, e um favorito continua abrindo sempre o mês da vez.
    if (periodo.mes === mesAtual) setParams({}, { replace: true })
    else setParams(periodo.ano ? { ano: periodo.ano } : { mes: periodo.mes! }, { replace: true })
  }

  return (
    <div className="px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <div className="flex items-center justify-between">
        <h1 className="text-3xl font-semibold">Resumo</h1>
        <button
          type="button"
          onClick={() => setOculto((o) => !o)}
          aria-pressed={oculto}
          aria-label="Ocultar valores"
          className="grid size-10 place-items-center rounded-full text-tinta-suave hover:bg-white hover:text-tinta"
        >
          {oculto ? <IconeOlhoFechado /> : <IconeOlho />}
        </button>
      </div>

      {erro ? (
        <div className="mt-6 rounded-xl border border-borda bg-white p-8 text-center">
          <p className="font-medium">{erro}</p>
          <div className="mt-4 flex justify-center gap-3">
            <Botao variante="secundario" onClick={recarregar}>
              Tentar de novo
            </Botao>
            {/* Um endereço com um mês que não existe daria o mesmo erro para sempre. */}
            {params.size > 0 && <Botao onClick={() => setParams({})}>Ver o mês atual</Botao>}
          </div>
        </div>
      ) : !dados ? (
        <div className="flex justify-center py-16 text-azul" role="status">
          <Spinner className="size-6" />
          <span className="sr-only">Carregando resumo…</span>
        </div>
      ) : dados.primeiroMes === mesAtual && dados.entrou === 0 && dados.saiu === 0 ? (
        <SemMovimento />
      ) : (
        <>
          <Filtros periodo={ano ? { ano } : { mes: mes! }} primeiroMes={dados.primeiroMes} mesAtual={mesAtual} aoEscolher={escolher} />
          {/* Ao trocar de período, os números anteriores ficam esmaecidos até os novos chegarem. */}
          <div aria-busy={carregando} className={`transition-opacity ${carregando ? 'opacity-50' : ''}`}>
            <Painel dados={dados} mesAtual={mesAtual} oculto={oculto} aoEscolherMes={(m) => escolher({ mes: m })} />
          </div>
        </>
      )}
    </div>
  )
}

function SemMovimento() {
  return (
    <div className="mt-6 rounded-xl border border-borda bg-white px-6 py-10 text-center">
      <p className="font-medium">Ainda não há o que resumir</p>
      <p className="mt-1 text-sm text-tinta-suave">
        Quando você movimentar a conta, os gráficos aparecem aqui. Que tal{' '}
        <Link to="/transferir?aba=depositar" className="font-semibold text-azul hover:underline">
          fazer um depósito
        </Link>
        ?
      </p>
    </div>
  )
}

// ---------- filtros ----------

interface FiltrosProps {
  periodo: Periodo
  primeiroMes: string
  mesAtual: string
  aoEscolher: (periodo: Periodo) => void
}

function Filtros({ periodo, primeiroMes, mesAtual, aoEscolher }: FiltrosProps) {
  const anoEscolhido = periodo.ano ?? periodo.mes.slice(0, 4)
  const anos: string[] = []
  for (let a = Number(mesAtual.slice(0, 4)); a >= Number(primeiroMes.slice(0, 4)); a--) anos.push(String(a))

  // Meses AAAA-MM podem ser comparados como texto.
  const existe = (mes: string) => mes >= primeiroMes && mes <= mesAtual
  const mesesDoAno = Array.from({ length: 12 }, (_, i) => `${anoEscolhido}-${String(i + 1).padStart(2, '0')}`).filter(existe)

  /** O mesmo mês em outro ano, ou o mais perto que exista. */
  function mesEm(ano: string, numero: string): string {
    const mes = `${ano}-${numero}`
    return mes > mesAtual ? mesAtual : mes < primeiroMes ? primeiroMes : mes
  }

  const classeSelect = 'h-9 rounded-full border border-borda bg-white px-3 text-sm font-medium hover:border-tinta-suave/50'
  const classeModo = (ativo: boolean) =>
    `h-full rounded-full px-4 text-sm font-medium transition-colors ${ativo ? 'bg-azul text-white' : 'text-tinta hover:text-azul'}`

  return (
    <div className="mt-5 flex flex-wrap gap-2" role="group" aria-label="Período">
      <div className="flex h-9 rounded-full border border-borda bg-white">
        <button
          type="button"
          aria-pressed={!periodo.ano}
          onClick={() => periodo.ano && aoEscolher({ mes: mesEm(periodo.ano, '12') })}
          className={classeModo(!periodo.ano)}
        >
          Mensal
        </button>
        <button
          type="button"
          aria-pressed={Boolean(periodo.ano)}
          onClick={() => aoEscolher({ ano: anoEscolhido })}
          className={classeModo(Boolean(periodo.ano))}
        >
          Anual
        </button>
      </div>
      {periodo.mes && (
        <select aria-label="Mês" value={periodo.mes} onChange={(e) => aoEscolher({ mes: e.target.value })} className={classeSelect}>
          {mesesDoAno.map((m) => (
            <option key={m} value={m}>
              {formatarMes(m, 'completo').split(' ')[0]}
            </option>
          ))}
        </select>
      )}
      <select
        aria-label="Ano"
        value={anoEscolhido}
        onChange={(e) =>
          aoEscolher(periodo.mes ? { mes: mesEm(e.target.value, periodo.mes.slice(5)) } : { ano: e.target.value })
        }
        className={classeSelect}
      >
        {anos.map((a) => (
          <option key={a}>{a}</option>
        ))}
      </select>
    </div>
  )
}

// ---------- painel ----------

interface PainelProps {
  dados: DadosDoResumo
  mesAtual: string
  oculto: boolean
  aoEscolherMes: (mes: string) => void
}

function Painel({ dados, mesAtual, oculto, aoEscolherMes }: PainelProps) {
  // O período vem da resposta, e não da URL: enquanto a nova não chega, título e números continuam combinando.
  const { inicio, fim, anterior, meses, saldos } = dados
  const mes = inicio.slice(0, 7)
  const anual = mes !== fim.slice(0, 7)
  const hoje = diaEmBrasilia()
  const extrato = `/extrato?inicio=${inicio}&fim=${fim < hoje ? fim : hoje}`

  const nomeDoAnterior = anual ? String(Number(inicio.slice(0, 4)) - 1) : formatarMes(mesAnterior(mes), 'longo')
  const comparar = (formatado: (a: NonNullable<typeof anterior>) => string) =>
    anterior && !oculto && `Em ${nomeDoAnterior}: ${formatado(anterior)}`

  return (
    <>
      <section aria-labelledby="titulo-periodo" className="mt-6">
        <h2 id="titulo-periodo" className="text-lg font-semibold">
          {anual ? inicio.slice(0, 4) : formatarMes(mes, 'completo')}
          {fim.slice(0, 7) >= mesAtual && <span className="font-sans text-sm font-normal tracking-normal text-tinta-suave"> · até agora</span>}
        </h2>
        {/* No celular, um cartão com três linhas; em telas maiores, três cartões lado a lado. */}
        <dl className="mt-3 divide-y divide-borda rounded-xl border border-borda bg-white sm:grid sm:grid-cols-3 sm:gap-3 sm:divide-y-0 sm:border-0 sm:bg-transparent">
          <Numero rotulo="Entrou" valor={oculto ? OCULTO : formatarMoeda(dados.entrou)}>
            {comparar((a) => formatarMoeda(a.entrou))}
          </Numero>
          <Numero rotulo="Saiu" valor={oculto ? OCULTO : formatarMoeda(dados.saiu)}>
            {comparar((a) => formatarMoeda(a.saiu))}
          </Numero>
          <Numero rotulo="Diferença" valor={oculto ? OCULTO : formatarDiferenca(dados)}>
            {comparar(formatarDiferenca)}
          </Numero>
        </dl>
      </section>

      <div className="mt-5 grid gap-5 lg:grid-cols-2">
        <Cartao titulo="Gastos por categoria">
          {dados.saiu === 0 ? (
            <NadaEnviado />
          ) : (
            <>
              <GraficoDeCategorias
                categorias={dados.categorias}
                total={dados.saiu}
                oculto={oculto}
                linkDe={(categoria) => `${extrato}&categoria=${categoria}`}
              />
              {dados.categorias.length === 1 && dados.categorias[0].categoria === 'OUTROS' && (
                <p className="mt-4 text-sm text-tinta-suave">Escolha a categoria ao transferir, ou depois, abrindo o comprovante no extrato.</p>
              )}
            </>
          )}
        </Cartao>

        <Cartao titulo="Mês a mês">
          {/* Com um mês só, não há o que comparar: o gráfico seria um par de barras solto. */}
          {meses.length > 1 ? (
            <>
              <p className="mt-1 mb-4 text-sm text-tinta-suave">Toque num mês para ver os detalhes dele.</p>
              <GraficoPorMes meses={meses} escolhido={anual ? null : mes} oculto={oculto} aoEscolher={aoEscolherMes} />
              {!oculto && <TabelaPorMes meses={meses} />}
            </>
          ) : (
            <p className="mt-3 text-sm text-tinta-suave">Quando houver movimento em mais de um mês, a comparação aparece aqui.</p>
          )}
        </Cartao>

        <Cartao titulo="Evolução do saldo">
          {saldos.length > 0 ? (
            <>
              {/* A key muda com o período: o React recria o gráfico e o ponto em destaque volta para o último. */}
              <GraficoDoSaldo key={inicio + fim} saldos={saldos} anual={anual} oculto={oculto} />
              {!oculto && <TabelaDoSaldo saldos={saldos} />}
            </>
          ) : (
            <p className="mt-3 text-sm text-tinta-suave">A conta ainda não tinha movimento neste período.</p>
          )}
        </Cartao>

        <Cartao
          titulo="Para quem você mais enviou"
          acao={
            <Link to={extrato} className="shrink-0 text-sm font-semibold text-azul hover:underline">
              Ver extrato
            </Link>
          }
        >
          {dados.saiu === 0 ? <NadaEnviado /> : <Destinos destinos={dados.destinos} oculto={oculto} />}
        </Cartao>
      </div>
    </>
  )
}

/** "2026-01" -> "2025-12" */
function mesAnterior(mes: string): string {
  const [ano, m] = mes.split('-').map(Number)
  return m === 1 ? `${ano - 1}-12` : `${ano}-${String(m - 1).padStart(2, '0')}`
}

function formatarDiferenca({ entrou, saiu }: { entrou: number; saiu: number }): string {
  // Em centavos: 0,3 - 0,1 daria 0,19999999999999998.
  const centavos = Math.round(entrou * 100) - Math.round(saiu * 100)
  return centavos === 0 ? formatarMoeda(0) : formatarMovimento(centavos / 100, centavos > 0)
}

function Cartao({ titulo, acao, children }: { titulo: string; acao?: ReactNode; children: ReactNode }) {
  return (
    <section className="min-w-0 rounded-xl border border-borda bg-white p-5 sm:p-6">
      <div className="flex items-baseline justify-between gap-4">
        <h2 className="text-lg font-semibold">{titulo}</h2>
        {acao}
      </div>
      {children}
    </section>
  )
}

function NadaEnviado() {
  return <p className="mt-3 text-sm text-tinta-suave">Você não enviou dinheiro neste período.</p>
}

function Numero({ rotulo, valor, children }: { rotulo: string; valor: string; children: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-4 px-5 py-3.5 sm:block sm:rounded-xl sm:border sm:border-borda sm:bg-white sm:p-5">
      <dt className="text-sm text-tinta-suave">{rotulo}</dt>
      <dd className="text-right sm:text-left">
        <span className="block font-titulo text-xl font-semibold tracking-[-0.015em] sm:mt-1 sm:text-2xl">{valor}</span>
        {children && <span className="mt-1 block text-sm text-tinta-suave">{children}</span>}
      </dd>
    </div>
  )
}

// ---------- tabelas: os mesmos números dos gráficos, para quem prefere ler ou usa leitor de tela ----------

function Tabela({ colunas, children }: { colunas: string[]; children: ReactNode }) {
  return (
    <details className="mt-2 border-t border-borda pt-4">
      <summary className="cursor-pointer text-sm font-semibold text-azul hover:underline">Ver em tabela</summary>
      <div className="mt-3 max-h-72 overflow-auto">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-borda text-left text-tinta-suave">
              {colunas.map((coluna, i) => (
                <th key={coluna} scope="col" className={`py-2 font-medium ${i === 0 ? '' : 'pl-4 text-right'}`}>
                  {coluna}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-borda tabular-nums">{children}</tbody>
        </table>
      </div>
    </details>
  )
}

function TabelaPorMes({ meses }: { meses: MesDoResumo[] }) {
  return (
    <Tabela colunas={['Mês', 'Entrou', 'Saiu']}>
      {meses.map((m) => (
        <tr key={m.mes}>
          <th scope="row" className="py-2 text-left font-medium">
            {formatarMes(m.mes, 'completo')}
          </th>
          <td className="py-2 pl-4 text-right">{formatarMoeda(m.entrou)}</td>
          <td className="py-2 pl-4 text-right">{formatarMoeda(m.saiu)}</td>
        </tr>
      ))}
    </Tabela>
  )
}

function TabelaDoSaldo({ saldos }: { saldos: SaldoNoDia[] }) {
  return (
    <Tabela colunas={['Fim do dia', 'Saldo']}>
      {saldos.map((s) => (
        <tr key={s.dia}>
          <th scope="row" className="py-2 text-left font-medium">
            {formatarDiaCurto(s.dia)}
          </th>
          <td className="py-2 pl-4 text-right">{formatarMoeda(s.saldo)}</td>
        </tr>
      ))}
    </Tabela>
  )
}

// ---------- para quem foi ----------

function Destinos({ destinos: { maiores, outros }, oculto }: { destinos: DadosDoResumo['destinos']; oculto: boolean }) {
  const maior = Math.max(...maiores.map((d) => d.total), outros?.total ?? 0)

  return (
    <ul className="mt-4 space-y-4">
      {maiores.map((d) => (
        <Barra key={d.conta} rotulo={d.nome} quantidade={d.quantidade} total={d.total} maior={maior} oculto={oculto} />
      ))}
      {outros && (
        <Barra
          rotulo={outros.pessoas === 1 ? 'Outra pessoa' : `Outras ${outros.pessoas} pessoas`}
          quantidade={outros.quantidade}
          total={outros.total}
          maior={maior}
          oculto={oculto}
          neutra
        />
      )}
    </ul>
  )
}

interface BarraProps {
  rotulo: string
  quantidade: number
  total: number
  /** A maior soma da lista, que ocupa a largura toda. */
  maior: number
  oculto: boolean
  /** "Outras pessoas" não é uma pessoa: fica em cinza. */
  neutra?: boolean
}

function Barra({ rotulo, quantidade, total, maior, oculto, neutra = false }: BarraProps) {
  return (
    <li>
      <div className="flex items-baseline justify-between gap-4 text-sm">
        <p className="min-w-0">
          <span className="font-medium break-words">{rotulo}</span>
          <span className="text-tinta-suave"> · {quantidade === 1 ? '1 envio' : `${quantidade} envios`}</span>
        </p>
        <p className="shrink-0 font-semibold tabular-nums">{oculto ? '••••' : formatarMoeda(total)}</p>
      </div>
      {/* O valor já está escrito ao lado; a barra só ajuda a comparar de relance. */}
      <div
        aria-hidden="true"
        className={`mt-1.5 h-2 rounded-r-sm ${neutra ? 'bg-tinta-suave/40' : 'bg-cobre-escuro'}`}
        style={{ width: `${(total / maior) * 100}%`, minWidth: 2 }}
      />
    </li>
  )
}
