import { useCallback, useState, type SubmitEvent } from 'react'
import type { ChavePix, Limites, TipoChavePix } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { CampoDinheiro } from '../../components/CampoDinheiro'
import { CampoSenha } from '../../components/CampoSenha'
import { useDados } from '../../hooks/useDados'
import { useEnvio } from '../../hooks/useEnvio'
import { formatarChave, NOME_DO_TIPO } from '../../util/destino'
import { formatarDataHora, formatarMoeda } from '../../util/formato'

const MAXIMO_DE_CHAVES = 5
const LIMITE_NOTURNO = 10_000

export function PixELimites() {
  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Pix e limites" voltarPara="/perfil" />
      <div className="mt-6 space-y-5">
        <MinhasChaves />
        <LimiteDiario />
      </div>
    </div>
  )
}

/** Enquanto busca, ou se a busca falhar. */
function Esperando({ erro, aoTentar }: { erro?: string; aoTentar: () => void }) {
  if (!erro) {
    return (
      <div className="mt-4 h-16 animate-pulse rounded-lg bg-fundo" role="status">
        <span className="sr-only">Carregando…</span>
      </div>
    )
  }
  return (
    <div className="mt-4 flex flex-col items-start gap-3">
      <Alerta>{erro}</Alerta>
      <Botao variante="secundario" onClick={aoTentar}>
        Tentar de novo
      </Botao>
    </div>
  )
}

// ---------- chaves ----------

function MinhasChaves() {
  const { requisitarAutenticado } = useAuth()
  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<ChavePix[]>('/pix/chaves', { signal: sinal }),
    [requisitarAutenticado],
  )
  const busca = useDados(buscar)
  // Depois de cadastrar ou excluir, a lista daqui vale mais do que a que foi buscada.
  const [alteradas, setAlteradas] = useState<ChavePix[] | null>(null)
  const chaves = alteradas ?? busca.dados
  const { enviando, erro, enviar } = useEnvio()

  function cadastrar(tipo: TipoChavePix) {
    void enviar({}, async () => {
      const nova = await requisitarAutenticado<ChavePix>('/pix/chaves', { method: 'POST', corpo: { tipo } })
      setAlteradas([...(chaves ?? []), nova])
    })
  }

  function excluir(id: number) {
    void enviar({}, async () => {
      await requisitarAutenticado<void>(`/pix/chaves/${id}`, { method: 'DELETE' })
      setAlteradas((chaves ?? []).filter((c) => c.id !== id))
    })
  }

  // CPF, e-mail e telefone só existem uma vez por pessoa; aleatórias podem ser várias.
  const disponiveis = (['CPF', 'EMAIL', 'TELEFONE', 'ALEATORIA'] as const).filter(
    (tipo) => tipo === 'ALEATORIA' || !chaves?.some((c) => c.tipo === tipo),
  )

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <div className="flex items-baseline justify-between gap-4">
        <h2 className="text-lg font-semibold">Minhas chaves Pix</h2>
        {chaves && (
          <p className="text-sm text-tinta-suave tabular-nums">
            {chaves.length} de {MAXIMO_DE_CHAVES}
          </p>
        )}
      </div>
      <p className="mt-1 text-sm text-tinta-suave">
        Quem tem uma chave sua transfere sem precisar do número da conta, e vê o seu nome antes de confirmar.
      </p>

      {!chaves ? (
        <Esperando erro={busca.erro} aoTentar={busca.recarregar} />
      ) : (
        <>
          {erro && (
            <div className="mt-4">
              <Alerta>{erro}</Alerta>
            </div>
          )}
          {chaves.length === 0 ? (
            <p className="mt-4 rounded-lg bg-fundo px-4 py-3 text-sm">Você ainda não tem chaves. Cadastre a primeira abaixo.</p>
          ) : (
            <ul className="mt-3 divide-y divide-borda">
              {chaves.map((chave) => (
                <LinhaDaChave key={chave.id} chave={chave} ocupado={enviando} aoExcluir={() => excluir(chave.id)} />
              ))}
            </ul>
          )}

          {chaves.length < MAXIMO_DE_CHAVES ? (
            <div className="mt-5">
              <p className="text-sm font-medium">Cadastrar chave</p>
              <div className="mt-2 flex flex-wrap gap-2">
                {disponiveis.map((tipo) => (
                  <button
                    key={tipo}
                    type="button"
                    disabled={enviando}
                    onClick={() => cadastrar(tipo)}
                    className="h-10 rounded-full border border-borda px-4 text-sm font-medium transition-colors hover:border-azul/40 hover:bg-azul-claro disabled:opacity-60"
                  >
                    {NOME_DO_TIPO[tipo]}
                  </button>
                ))}
              </div>
              <p className="mt-2 text-sm text-tinta-suave">
                CPF, e-mail e telefone são sempre os do seu cadastro. A aleatória não revela nenhum dado seu.
              </p>
            </div>
          ) : (
            <p className="mt-5 text-sm text-tinta-suave">Você chegou ao máximo. Exclua uma chave para cadastrar outra.</p>
          )}
        </>
      )}
    </section>
  )
}

interface LinhaDaChaveProps {
  chave: ChavePix
  ocupado: boolean
  aoExcluir: () => void
}

function LinhaDaChave({ chave, ocupado, aoExcluir }: LinhaDaChaveProps) {
  const [confirmando, setConfirmando] = useState(false)
  const [copiada, setCopiada] = useState(false)
  const valor = formatarChave(chave.tipo, chave.valor)

  async function copiar() {
    try {
      await navigator.clipboard.writeText(chave.valor)
      setCopiada(true)
      setTimeout(() => setCopiada(false), 2000)
    } catch {
      // O navegador não deixou copiar; a chave continua na tela para copiar à mão.
    }
  }

  const acao = 'h-9 rounded-md px-2.5 text-sm font-semibold disabled:opacity-60'
  return (
    <li className="flex flex-wrap items-center justify-between gap-x-4 gap-y-2 py-3">
      {/* Para leitores de tela, que não percebem o texto do botão mudar sozinho. */}
      <span role="status" className="sr-only">
        {copiada && 'Chave copiada.'}
      </span>
      <div className="min-w-0">
        <p className="text-sm text-tinta-suave">{NOME_DO_TIPO[chave.tipo]}</p>
        <p className="font-medium break-all">{valor}</p>
      </div>
      {confirmando ? (
        <div className="-mr-2.5 flex">
          <button type="button" disabled={ocupado} onClick={aoExcluir} className={`${acao} text-erro hover:bg-erro-claro`}>
            Confirmar exclusão
          </button>
          <button type="button" disabled={ocupado} onClick={() => setConfirmando(false)} className={`${acao} text-azul hover:bg-azul-claro`}>
            Cancelar
          </button>
        </div>
      ) : (
        <div className="-mr-2.5 flex">
          {/* O CPF chega mascarado da API, então não há o que copiar. */}
          {chave.tipo !== 'CPF' && (
            <button type="button" onClick={copiar} className={`${acao} text-azul hover:bg-azul-claro`}>
              {copiada ? 'Copiada!' : 'Copiar'}
              <span className="sr-only"> {valor}</span>
            </button>
          )}
          <button type="button" onClick={() => setConfirmando(true)} className={`${acao} text-azul hover:bg-azul-claro`}>
            Excluir<span className="sr-only"> {valor}</span>
          </button>
        </div>
      )}
    </li>
  )
}

// ---------- limite ----------

function LimiteDiario() {
  const { requisitarAutenticado } = useAuth()
  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Limites>('/limites', { signal: sinal }),
    [requisitarAutenticado],
  )
  const busca = useDados(buscar)
  const [alterado, setAlterado] = useState<Limites | null>(null)
  const limites = alterado ?? busca.dados
  const [editando, setEditando] = useState(false)
  const { enviando, erro, enviar } = useEnvio()

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <h2 className="text-lg font-semibold">Limite diário</h2>
      <p className="mt-1 text-sm text-tinta-suave">
        Soma tudo o que sai da conta das 6h às 20h, por Pix ou transferência. À noite, o máximo é{' '}
        {formatarMoeda(LIMITE_NOTURNO)} ou o seu limite, o que for menor.
      </p>

      {!limites ? (
        <Esperando erro={busca.erro} aoTentar={busca.recarregar} />
      ) : (
        <>
          <Uso limites={limites} />

          {limites.aumento && (
            <div className="mt-4 flex flex-col items-start gap-3 rounded-lg border border-cobre/40 bg-cobre-claro px-4 py-3 text-sm">
              {erro && <Alerta>{erro}</Alerta>}
              <p>
                Aumento para <strong className="font-semibold">{formatarMoeda(limites.aumento.valor)}</strong> pedido. Vale a
                partir de {formatarDataHora(limites.aumento.valeEm)}. Não foi você? Cancele e troque a senha.
              </p>
              <button
                type="button"
                disabled={enviando}
                // Informar o limite atual cancela o aumento.
                onClick={() =>
                  void enviar({}, async () =>
                    setAlterado(
                      await requisitarAutenticado<Limites>('/limites/diario', {
                        method: 'PUT',
                        corpo: { valor: limites.limiteDiario },
                      }),
                    ),
                  )
                }
                className="font-semibold text-azul hover:underline disabled:opacity-60"
              >
                {enviando ? 'Cancelando…' : 'Cancelar aumento'}
              </button>
            </div>
          )}

          {editando ? (
            <AlterarLimite
              limites={limites}
              aoSalvar={(novo) => {
                setAlterado(novo)
                setEditando(false)
              }}
              aoCancelar={() => setEditando(false)}
            />
          ) : (
            <Botao variante="secundario" className="mt-5" onClick={() => setEditando(true)}>
              Alterar limite
            </Botao>
          )}
        </>
      )}
    </section>
  )
}

function Uso({ limites }: { limites: Limites }) {
  const { usado, limiteAgora, disponivel, periodo } = limites
  // Pode passar de 100% se a pessoa diminuiu o limite depois de já ter usado mais.
  const porcentagem = limiteAgora === 0 ? 100 : Math.min(100, Math.round((usado / limiteAgora) * 100))
  const quando = periodo === 'DIA' ? 'hoje' : 'nesta noite'

  return (
    <div className="mt-4">
      <p className="font-titulo text-2xl font-semibold">{formatarMoeda(limites.limiteDiario)}</p>
      <div
        role="meter"
        aria-label={`Limite usado ${quando}`}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={porcentagem}
        className="mt-3 h-2 overflow-hidden rounded-full bg-azul-claro"
      >
        <div
          className="h-full rounded-full bg-azul"
          // Já usou alguma coisa? Então a barra não pode parecer vazia.
          style={{ width: `${usado > 0 ? Math.max(porcentagem, 1) : porcentagem}%` }}
        />
      </div>
      <p className="mt-2 text-sm text-tinta-suave">
        {formatarMoeda(usado)} usados {quando}. Você ainda pode transferir {formatarMoeda(disponivel)}.
      </p>
    </div>
  )
}

interface AlterarLimiteProps {
  limites: Limites
  aoSalvar: (novo: Limites) => void
  aoCancelar: () => void
}

function AlterarLimite({ limites, aoSalvar, aoCancelar }: AlterarLimiteProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [centavos, setCentavos] = useState(Math.round(limites.limiteDiario * 100))
  const [senhaAtual, setSenhaAtual] = useState('')
  // Calculado a cada render, sem estado próprio: o campo de senha aparece e some conforme o valor.
  const aumentando = centavos > Math.round(limites.limiteDiario * 100)

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const validacao = {
      valor:
        centavos > Math.round(limites.limiteMaximo * 100)
          ? `O limite máximo é de ${formatarMoeda(limites.limiteMaximo)}.`
          : undefined,
      senhaAtual: aumentando && !senhaAtual ? 'Informe a senha atual.' : undefined,
    }
    void enviar(validacao, async () => {
      const corpo = { valor: centavos / 100, ...(aumentando && { senhaAtual }) }
      aoSalvar(await requisitarAutenticado<Limites>('/limites/diario', { method: 'PUT', corpo }))
    })
  }

  return (
    <form onSubmit={aoEnviar} noValidate className="mt-5 flex flex-col gap-5 border-t border-borda pt-5">
      {erro && <Alerta>{erro}</Alerta>}
      <CampoDinheiro
        rotulo="Novo limite diário"
        autoFocus
        centavos={centavos}
        aoMudar={(novo) => {
          setCentavos(novo)
          limparErro('valor')
        }}
        erro={erros.valor}
        dica={
          aumentando
            ? 'O aumento só vale depois de 24 horas, para proteger você se alguém pegar seu celular.'
            : 'Diminuir vale na hora. Com R$ 0,00, nada sai da conta.'
        }
      />
      {aumentando && (
        <CampoSenha
          rotulo="Senha atual"
          name="senhaAtual"
          autoComplete="current-password"
          value={senhaAtual}
          onChange={(e) => {
            setSenhaAtual(e.target.value)
            limparErro('senhaAtual')
          }}
          erro={erros.senhaAtual}
        />
      )}
      <div className="flex flex-wrap gap-3">
        <Botao type="submit" carregando={enviando}>
          {enviando ? 'Salvando…' : aumentando ? 'Pedir aumento' : 'Salvar limite'}
        </Botao>
        <Botao type="button" variante="secundario" onClick={aoCancelar} disabled={enviando}>
          Cancelar
        </Botao>
      </div>
    </form>
  )
}
