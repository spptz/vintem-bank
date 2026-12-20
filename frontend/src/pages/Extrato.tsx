import { useCallback, useState, type ReactNode, type SubmitEvent } from 'react'
import { useSearchParams } from 'react-router'
import type { Categoria, ExtratoResponse, ItemDoExtrato } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { IconeOlho, IconeOlhoFechado } from '../components/Icones'
import { LinhaDeLancamento } from '../components/LinhaDeLancamento'
import { OpcoesDeCategoria } from '../components/OpcoesDeCategoria'
import { useDados } from '../hooks/useDados'
import { useSaldoOculto } from '../hooks/useSaldoOculto'
import { lerCategoria } from '../util/categorias'
import {
  diaEmBrasilia,
  formatarDia,
  formatarDiaCurto,
  formatarHora,
  somarDias,
  umAnoAntes,
} from '../util/formato'

const ATALHOS = [7, 30, 90] as const
const PADRAO = 30
const DATA = /^\d{4}-\d{2}-\d{2}$/

interface Filtro {
  inicio: string
  fim: string
  /** Preenchido quando o período é um dos atalhos (7, 30 ou 90 dias). */
  dias?: number
  /** Só o que saiu nesta categoria; sem ela, tudo. */
  categoria?: Categoria
  pagina: number
}

/**
 * O filtro mora na URL (?dias=7&pagina=2 ou ?inicio=...&fim=...): o F5, o botão
 * voltar e um link copiado mostram exatamente o mesmo extrato.
 */
function lerFiltro(params: URLSearchParams, hoje: string): Filtro {
  const pagina = Math.max(1, Math.floor(Number(params.get('pagina'))) || 1)
  const categoria = lerCategoria(params.get('categoria'))
  const inicio = params.get('inicio')
  const fim = params.get('fim')
  if (inicio && fim && DATA.test(inicio) && DATA.test(fim)) return { inicio, fim, categoria, pagina }

  const pedido = Number(params.get('dias'))
  const dias = (ATALHOS as readonly number[]).includes(pedido) ? pedido : PADRAO
  return { inicio: somarDias(hoje, -(dias - 1)), fim: hoje, dias, categoria, pagina }
}

export function Extrato() {
  const { requisitarAutenticado } = useAuth()
  // useSearchParams: como useState, mas o valor fica na URL.
  const [params, setParams] = useSearchParams()
  const [oculto, setOculto] = useSaldoOculto()
  const [editandoPeriodo, setEditandoPeriodo] = useState(false)

  const hoje = diaEmBrasilia()
  const filtro = lerFiltro(params, hoje)
  const { inicio, fim, categoria, pagina } = filtro
  const personalizado = filtro.dias === undefined

  const buscar = useCallback(
    (sinal: AbortSignal) =>
      requisitarAutenticado<ExtratoResponse>(
        `/extrato?inicio=${inicio}&fim=${fim}&pagina=${pagina}${categoria ? `&categoria=${categoria}` : ''}`,
        { signal: sinal },
      ),
    [requisitarAutenticado, inicio, fim, categoria, pagina],
  )
  const { dados, erro, carregando, recarregar } = useDados(buscar)

  function escolherAtalho(dias: number) {
    setEditandoPeriodo(false)
    setParams({ ...(dias !== PADRAO && { dias: String(dias) }), ...(categoria && { categoria }) })
  }

  // Filtro diferente do padrão (30 dias)? Então vale oferecer o "Limpar filtro".
  const filtroAlterado = personalizado || filtro.dias !== PADRAO || categoria !== undefined

  function limparFiltro() {
    setEditandoPeriodo(false)
    // Sem parâmetros = 30 dias, página 1. setParams troca a URL inteira (não mescla),
    // então a página some junto e a lista recomeça do início.
    setParams({})
  }

  function aplicarPeriodo(novoInicio: string, novoFim: string) {
    setEditandoPeriodo(false)
    setParams({ inicio: novoInicio, fim: novoFim, ...(categoria && { categoria }) })
  }

  function escolherCategoria(nova: Categoria | undefined) {
    const proximos = new URLSearchParams(params)
    if (nova) proximos.set('categoria', nova)
    else proximos.delete('categoria')
    proximos.delete('pagina') // outra lista: recomeça da primeira página
    setParams(proximos)
  }

  function irParaPagina(nova: number) {
    const proximos = new URLSearchParams(params)
    if (nova === 1) proximos.delete('pagina')
    else proximos.set('pagina', String(nova))
    setParams(proximos)
    window.scrollTo({ top: 0 })
  }

  return (
    <div className="px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <div className="flex items-center justify-between gap-4">
        <h1 className="text-3xl font-semibold">Extrato</h1>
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

      {/* Filtro de período */}
      <div className="mt-5 flex flex-wrap gap-2" role="group" aria-label="Período">
        {ATALHOS.map((dias) => (
          <Chip key={dias} ativo={!editandoPeriodo && filtro.dias === dias} onClick={() => escolherAtalho(dias)}>
            {dias} dias
          </Chip>
        ))}
        <Chip ativo={editandoPeriodo || personalizado} onClick={() => setEditandoPeriodo((e) => !e)}>
          Personalizado
        </Chip>
        <select
          aria-label="Categoria"
          value={categoria ?? ''}
          onChange={(e) => escolherCategoria(lerCategoria(e.target.value))}
          className={`h-9 rounded-full border bg-white px-3 text-sm font-medium ${
            categoria ? 'border-azul text-azul' : 'border-borda text-tinta hover:border-tinta-suave/50'
          }`}
        >
          <option value="">Todas as categorias</option>
          <OpcoesDeCategoria />
        </select>
      </div>

      {editandoPeriodo && (
        <FormPeriodo inicial={{ inicio, fim }} hoje={hoje} aoAplicar={aplicarPeriodo} aoCancelar={() => setEditandoPeriodo(false)} />
      )}

      <div className="mt-4 flex flex-wrap items-center gap-x-3 gap-y-1">
        <p className="text-sm text-tinta-suave">
          {formatarDiaCurto(inicio)} a {formatarDiaCurto(fim)}
          {dados && !carregando && ` · ${dados.totalItens} ${dados.totalItens === 1 ? 'lançamento' : 'lançamentos'}`}
        </p>
        {filtroAlterado && (
          <button type="button" onClick={limparFiltro} className="text-sm font-semibold text-azul hover:underline">
            Limpar filtro
          </button>
        )}
      </div>

      {/* Resultado */}
      <section className="mt-3 rounded-xl border border-borda bg-white" aria-busy={carregando}>
        {erro ? (
          <div className="p-5">
            <Alerta>{erro}</Alerta>
            <Botao variante="secundario" onClick={recarregar} className="mt-4">
              Tentar de novo
            </Botao>
          </div>
        ) : !dados ? (
          <EsqueletoDoExtrato />
        ) : dados.itens.length === 0 ? (
          <Vazio
            temItens={dados.totalItens > 0}
            aoIrParaInicio={() => irParaPagina(1)}
          />
        ) : (
          // Durante a troca de página, a lista anterior fica esmaecida em vez de sumir.
          <div className={`px-5 pb-3 transition-opacity ${carregando ? 'opacity-50' : ''}`}>
            {agruparPorDia(dados.itens).map(({ dia, itens }) => (
              <div key={dia}>
                <h2 className="pt-5 pb-1 text-sm font-semibold text-tinta-suave">{formatarDia(dia, hoje)}</h2>
                <ul className="divide-y divide-borda">
                  {itens.map((item) => (
                    <LinhaDeLancamento
                      key={item.lancamentoId}
                      item={item}
                      detalhe={formatarHora(item.dataHora)}
                      oculto={oculto}
                      mostrarSaldo
                    />
                  ))}
                </ul>
              </div>
            ))}
          </div>
        )}
      </section>

      {dados && dados.totalPaginas > 1 && (
        <nav aria-label="Paginação" className="mt-4 flex items-center justify-between gap-3">
          <Botao variante="secundario" disabled={pagina <= 1 || carregando} onClick={() => irParaPagina(pagina - 1)}>
            Anterior
          </Botao>
          <span className="text-sm text-tinta-suave tabular-nums" aria-live="polite">
            Página {pagina} de {dados.totalPaginas}
          </span>
          <Botao
            variante="secundario"
            disabled={pagina >= dados.totalPaginas || carregando}
            onClick={() => irParaPagina(pagina + 1)}
          >
            Próxima
          </Botao>
        </nav>
      )}
    </div>
  )
}

/** Junta os lançamentos (já do mais novo ao mais antigo) por dia de Brasília. */
function agruparPorDia(itens: ItemDoExtrato[]) {
  const grupos: { dia: string; itens: ItemDoExtrato[] }[] = []
  for (const item of itens) {
    const dia = diaEmBrasilia(new Date(item.dataHora))
    const ultimo = grupos.at(-1)
    if (ultimo?.dia === dia) ultimo.itens.push(item)
    else grupos.push({ dia, itens: [item] })
  }
  return grupos
}

function Chip({ ativo, onClick, children }: { ativo: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={ativo}
      className={`h-9 rounded-full border px-4 text-sm font-medium transition-colors ${
        ativo ? 'border-azul bg-azul text-white' : 'border-borda bg-white text-tinta hover:border-tinta-suave/50'
      }`}
    >
      {children}
    </button>
  )
}

interface FormPeriodoProps {
  inicial: { inicio: string; fim: string }
  hoje: string
  aoAplicar: (inicio: string, fim: string) => void
  aoCancelar: () => void
}

function FormPeriodo({ inicial, hoje, aoAplicar, aoCancelar }: FormPeriodoProps) {
  const [inicio, setInicio] = useState(inicial.inicio)
  const [fim, setFim] = useState(inicial.fim)
  const [erro, setErro] = useState<string | null>(null)

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    // Datas AAAA-MM-DD podem ser comparadas como texto.
    if (!inicio || !fim) return setErro('Informe as duas datas.')
    if (inicio > fim) return setErro('A data inicial precisa ser antes da final.')
    if (inicio < umAnoAntes(fim)) return setErro('O período pode ter no máximo 1 ano.')
    aoAplicar(inicio, fim)
  }

  const classeCampo =
    'h-11 w-full rounded-lg border border-borda bg-white px-3 text-tinta focus:border-azul focus:ring-3 focus:ring-azul/15 focus:outline-none'

  return (
    <form onSubmit={aoEnviar} noValidate className="mt-4 rounded-xl border border-borda bg-white p-4">
      <div className="grid grid-cols-2 gap-3">
        <label className="text-sm font-medium">
          De
          <input type="date" value={inicio} max={hoje} onChange={(e) => setInicio(e.target.value)} className={`mt-1.5 ${classeCampo}`} />
        </label>
        <label className="text-sm font-medium">
          Até
          <input type="date" value={fim} max={hoje} onChange={(e) => setFim(e.target.value)} className={`mt-1.5 ${classeCampo}`} />
        </label>
      </div>
      {erro && (
        <p role="alert" className="mt-3 text-sm text-erro">
          {erro}
        </p>
      )}
      <div className="mt-4 flex justify-end gap-2">
        <Botao type="button" variante="fantasma" onClick={aoCancelar} className="h-10">
          Cancelar
        </Botao>
        <Botao type="submit" className="h-10">
          Aplicar
        </Botao>
      </div>
    </form>
  )
}

function Vazio({ temItens, aoIrParaInicio }: { temItens: boolean; aoIrParaInicio: () => void }) {
  if (temItens) {
    // Ex.: ?pagina=99 numa lista que tem só 3 páginas.
    return (
      <div className="px-5 py-10 text-center">
        <p className="font-medium">Esta página não existe.</p>
        <button type="button" onClick={aoIrParaInicio} className="mt-2 text-sm font-semibold text-azul hover:underline">
          Ir para a primeira página
        </button>
      </div>
    )
  }
  return (
    <div className="px-5 py-10 text-center">
      <p className="font-medium">Nenhum lançamento neste período</p>
      <p className="mt-1 text-sm text-tinta-suave">Tente um período maior ou outro filtro.</p>
    </div>
  )
}

function EsqueletoDoExtrato() {
  return (
    <div className="px-5 py-3" role="status" aria-label="Carregando extrato">
      <span className="mt-3 mb-2 block h-3.5 w-20 animate-pulse rounded bg-fundo" />
      {[1, 2, 3, 4].map((i) => (
        <div key={i} className="flex animate-pulse items-center gap-3 py-3.5">
          <span className="size-10 rounded-full bg-fundo" />
          <span className="flex-1 space-y-2">
            <span className="block h-3.5 w-2/3 rounded bg-fundo" />
            <span className="block h-3 w-1/4 rounded bg-fundo" />
          </span>
          <span className="h-3.5 w-20 rounded bg-fundo" />
        </div>
      ))}
    </div>
  )
}
