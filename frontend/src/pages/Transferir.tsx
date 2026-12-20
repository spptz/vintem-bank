import { useCallback, useRef, useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import { ErroDaApi } from '../api/cliente'
import type { Categoria, ComprovanteTransferencia, Conta, Contatos, Limites, Titular } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoDinheiro } from '../components/CampoDinheiro'
import { CampoSelecao } from '../components/CampoSelecao'
import { CampoTexto } from '../components/CampoTexto'
import { CartaoComprovante } from '../components/CartaoComprovante'
import { EscolherCategoria } from '../components/EscolherCategoria'
import { FaixaDeContatos } from '../components/FaixaDeContatos'
import { OpcoesDeCategoria } from '../components/OpcoesDeCategoria'
import { SaldoDisponivel } from '../components/SaldoDisponivel'
import { SalvarContato } from '../components/SalvarContato'
import { useDados } from '../hooks/useDados'
import { CATEGORIAS, lerCategoria } from '../util/categorias'
import { CHAVE_DE_DEMONSTRACAO, novaChaveDeIdempotencia } from '../util/conta'
import { identificarDestino, NOME_DO_TIPO, type Destino } from '../util/destino'
import { formatarMoeda } from '../util/formato'

const MAXIMO_DO_COMENTARIO = 140

/** O que a pessoa preencheu. */
interface Dados {
  /** O texto do campo: número de conta ou chave Pix. */
  destino: string
  /** Só quando o número serve como CPF e como celular: o que a pessoa disse que é. */
  tipoEscolhido?: Destino['tipo']
  centavos: number
  comentario: string
  categoria: Categoria
}

const VAZIO: Dados = { destino: '', centavos: 0, comentario: '', categoria: 'OUTROS' }

/**
 * Em que passo do fluxo estamos. Cada passo carrega só o que precisa:
 * a confirmação já tem o destinatário e a chave; o comprovante, a resposta da API.
 */
type Passo =
  | { passo: 'formulario' }
  | { passo: 'confirmacao'; destino: Destino; destinatario: Titular; chave: string }
  | { passo: 'comprovante'; comprovante: ComprovanteTransferencia }

export function Transferir() {
  const { requisitarAutenticado } = useAuth()
  const [passo, setPasso] = useState<Passo>({ passo: 'formulario' })

  // O formulário mora aqui (e não dentro do passo 1) para sobreviver ao "Voltar"
  // da confirmação: a pessoa volta e encontra o que digitou.
  const [dados, setDados] = useState(VAZIO)

  const buscarConta = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Conta>('/conta', { signal: sinal }),
    [requisitarAutenticado],
  )
  const buscarLimites = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Limites>('/limites', { signal: sinal }),
    [requisitarAutenticado],
  )
  const buscarContatos = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Contatos>('/contatos', { signal: sinal }),
    [requisitarAutenticado],
  )
  const saldo = useDados(buscarConta)
  const limites = useDados(buscarLimites)
  // Se a lista falhar, a tela segue sem ela: os contatos são um atalho, não uma necessidade.
  const contatos = useDados(buscarContatos)

  function recomecar() {
    setDados(VAZIO)
    setPasso({ passo: 'formulario' })
    saldo.recarregar()
    limites.recarregar()
    contatos.recarregar()
  }

  const salvarContato = (titular: Titular) => (
    <SalvarContato
      titular={titular}
      jaSalvo={contatos.dados?.salvos.some((c) => c.conta === titular.conta) ?? false}
      aoSalvar={contatos.recarregar}
    />
  )

  function buscarDestinatario({ tipo, valor }: Destino): Promise<Titular> {
    if (tipo === 'CONTA') return requisitarAutenticado<Titular>(`/contas/${encodeURIComponent(valor)}`)
    // A chave vai no corpo, e não na URL: ela pode ser um CPF ou um e-mail.
    return requisitarAutenticado<Titular>('/pix/consultas', { method: 'POST', corpo: { tipo, chave: valor } })
  }

  function enviar({ destino, destinatario, chave }: Extract<Passo, { passo: 'confirmacao' }>) {
    const comum = { valor: dados.centavos / 100, comentario: dados.comentario, categoria: dados.categoria }
    const [rota, corpo] =
      destino.tipo === 'CONTA'
        ? ['/transferencias', { ...comum, contaDestino: destinatario.conta }]
        : // Junto com a chave vai a conta que a pessoa acabou de conferir. Se a chave tiver
          // mudado de dono nesse meio-tempo, a API recusa em vez de pagar outra pessoa.
          ['/pix/transferencias', { ...comum, tipo: destino.tipo, chave: destino.valor, contaConfirmada: destinatario.conta }]
    return requisitarAutenticado<ComprovanteTransferencia>(rota, {
      method: 'POST',
      corpo,
      headers: { 'Idempotency-Key': chave },
    })
  }

  if (passo.passo === 'comprovante') {
    const { comprovante } = passo
    return (
      <div className="space-y-4">
        <CartaoComprovante
          comprovante={comprovante}
          titulo={comprovante.viaPix ? 'Pix enviado' : 'Transferência feita'}
          sucesso
        />
        {comprovante.categoria && <EscolherCategoria transacaoId={comprovante.transacaoId} inicial={comprovante.categoria} />}
        {salvarContato(comprovante.destino)}
        <div className="grid grid-cols-2 gap-3">
          <Botao variante="secundario" onClick={recomecar}>
            Nova transferência
          </Botao>
          <Link
            to="/"
            className="inline-flex h-12 items-center justify-center rounded-lg bg-azul px-5 font-semibold text-white hover:bg-azul-forte"
          >
            Ir para o início
          </Link>
        </div>
      </div>
    )
  }

  if (passo.passo === 'confirmacao') {
    return (
      <div className="space-y-5">
        <Confirmacao
          destinatario={passo.destinatario}
          viaPix={passo.destino.tipo !== 'CONTA'}
          valor={dados.centavos / 100}
          comentario={dados.comentario.trim()}
          categoria={dados.categoria}
          aoVoltar={() => setPasso({ passo: 'formulario' })}
          aoConfirmar={async () => setPasso({ passo: 'comprovante', comprovante: await enviar(passo) })}
        />
        {salvarContato(passo.destinatario)}
      </div>
    )
  }

  return (
    <Formulario
      dados={dados}
      saldo={saldo.dados}
      carregandoSaldo={saldo.carregando}
      limites={limites.dados}
      contatos={contatos.dados}
      aoMudarContatos={contatos.recarregar}
      aoMudar={(mudancas) => setDados((atual) => ({ ...atual, ...mudancas }))}
      aoBuscarDestinatario={buscarDestinatario}
      // Uma chave nova a cada ida para a confirmação: reenviar a MESMA confirmação
      // repete a chave (sem cobrar duas vezes); uma transferência nova tem outra.
      aoContinuar={(destino, destinatario) =>
        setPasso({ passo: 'confirmacao', destino, destinatario, chave: novaChaveDeIdempotencia() })
      }
    />
  )
}

// --- Passo 1: formulário ---

interface FormularioProps {
  dados: Dados
  saldo?: Conta
  carregandoSaldo: boolean
  limites?: Limites
  contatos?: Contatos
  aoMudarContatos: () => void
  aoMudar: (mudancas: Partial<Dados>) => void
  aoBuscarDestinatario: (destino: Destino) => Promise<Titular>
  aoContinuar: (destino: Destino, destinatario: Titular) => void
}

/** "Hoje você ainda pode transferir R$ 18.500,00." */
function restante({ periodo, disponivel }: Limites): string {
  return periodo === 'DIA'
    ? `Hoje você ainda pode transferir ${formatarMoeda(disponivel)}.`
    : `Até as 6h você ainda pode transferir ${formatarMoeda(disponivel)}.`
}

function Formulario({ dados, saldo, limites, contatos, aoMudar, ...props }: FormularioProps) {
  const { centavos, comentario } = dados
  const [erros, setErros] = useState<{ destino?: string; valor?: string; comentario?: string }>({})
  const [erro, setErro] = useState<string | null>(null)
  const [buscando, setBuscando] = useState(false)
  const campoValor = useRef<HTMLInputElement>(null)

  const possiveis = identificarDestino(dados.destino)
  const emDuvida = possiveis.length > 1
  const destino = emDuvida ? possiveis.find((p) => p.tipo === dados.tipoEscolhido) : possiveis[0]

  function mudarDestino(texto: string) {
    aoMudar({ destino: texto, tipoEscolhido: undefined })
    setErros((atual) => ({ ...atual, destino: undefined }))
  }

  function escolherContato(conta: string) {
    mudarDestino(conta)
    campoValor.current?.focus() // o destino já está pronto; falta só o valor
  }

  const contatoEscolhido =
    destino && [...(contatos?.salvos ?? []), ...(contatos?.recentes ?? [])].find((c) => c.conta === destino.valor)

  function validar(): typeof erros {
    const encontrados: typeof erros = {}
    if (!dados.destino.trim()) encontrados.destino = 'Informe a conta ou a chave Pix de quem vai receber.'
    else if (emDuvida && !destino) encontrados.destino = 'Escolha abaixo se este número é um celular ou um CPF.'
    else if (!destino) encontrados.destino = 'Não reconhecemos essa conta ou chave. Confira se digitou tudo.'

    if (centavos <= 0) encontrados.valor = 'Informe um valor maior que zero.'
    else if (saldo && centavos > Math.round(saldo.saldo * 100)) encontrados.valor = 'Saldo insuficiente.'
    else if (limites && centavos > Math.round(limites.disponivel * 100))
      encontrados.valor = `Acima do seu limite. ${restante(limites)}`
    return encontrados
  }

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const encontrados = validar()
    setErros(encontrados)
    setErro(null)
    if (!destino || Object.keys(encontrados).length > 0) return

    setBuscando(true)
    try {
      props.aoContinuar(destino, await props.aoBuscarDestinatario(destino))
    } catch (e) {
      // 400, 404 e 422 (não existe, é sua, não pode receber) são sobre o campo do destino.
      if (e instanceof ErroDaApi && [400, 404, 422].includes(e.status)) setErros({ destino: e.message })
      else setErro(e instanceof ErroDaApi ? e.message : 'Algo deu errado. Tente de novo.')
      setBuscando(false)
    }
  }

  return (
    // Os contatos ficam fora do <form>: editar um apelido é outro formulário, e um não pode ficar dentro do outro.
    <div className="flex flex-col gap-5">
      {contatos && (
        <FaixaDeContatos
          contatos={contatos}
          contaEscolhida={destino?.valor}
          aoEscolher={escolherContato}
          aoMudar={props.aoMudarContatos}
        />
      )}
      <form onSubmit={aoEnviar} noValidate className="flex flex-col gap-5">
        <SaldoDisponivel
          conta={saldo}
          carregando={props.carregandoSaldo}
          acao={
            saldo &&
            saldo.saldo > 0 && (
              <button
                type="button"
                onClick={() => {
                  // Math.round: multiplicar decimais pode dar 114.99999999999999 em vez de 115.
                  aoMudar({ centavos: Math.round(saldo.saldo * 100) })
                  setErros((atual) => ({ ...atual, valor: undefined }))
                }}
                className="font-semibold text-azul hover:underline"
              >
                Transferir tudo
              </button>
            )
          }
        />
        {erro && <Alerta>{erro}</Alerta>}

        <div>
          <CampoTexto
            rotulo="Conta ou chave Pix"
            name="destino"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            autoFocus
            value={dados.destino}
            onChange={(e) => mudarDestino(e.target.value)}
            erro={erros.destino}
            dica={
              contatoEscolhido
                ? `Conta de ${contatoEscolhido.nome}.`
                : destino
                  ? `Reconhecemos: ${NOME_DO_TIPO[destino.tipo]}.`
                  : 'CPF, e-mail, celular, chave aleatória ou número da conta.'
            }
          />

          {emDuvida && (
            <fieldset className="mt-3 rounded-lg border border-borda bg-white px-4 py-3">
              <legend className="px-1 text-sm font-medium">Este número pode ser os dois. Qual é?</legend>
              <div className="flex flex-wrap gap-x-6 gap-y-2">
                {possiveis.map(({ tipo }) => (
                  <label key={tipo} className="flex items-center gap-2 text-sm">
                    <input
                      type="radio"
                      name="tipo"
                      className="size-4 accent-azul"
                      checked={dados.tipoEscolhido === tipo}
                      onChange={() => {
                        aoMudar({ tipoEscolhido: tipo })
                        setErros((atual) => ({ ...atual, destino: undefined }))
                      }}
                    />
                    {NOME_DO_TIPO[tipo]}
                  </label>
                ))}
              </div>
            </fieldset>
          )}

          {dados.destino === '' && (
            <p className="mt-1 text-sm text-tinta-suave">
              Não tem para quem enviar?{' '}
              <button
                type="button"
                onClick={() => mudarDestino(CHAVE_DE_DEMONSTRACAO)}
                className="font-semibold text-azul hover:underline"
              >
                Usar a conta de demonstração
              </button>
            </p>
          )}
        </div>

        <CampoDinheiro
          ref={campoValor}
          rotulo="Valor"
          centavos={centavos}
          aoMudar={(novo) => {
            aoMudar({ centavos: novo })
            setErros((atual) => ({ ...atual, valor: undefined }))
          }}
          erro={erros.valor}
          dica={limites && restante(limites)}
        />

        <CampoTexto
          rotulo="Comentário (opcional)"
          name="comentario"
          autoComplete="off"
          maxLength={MAXIMO_DO_COMENTARIO}
          value={comentario}
          onChange={(e) => aoMudar({ comentario: e.target.value })}
          dica={`Quem recebe também vê. ${comentario.length}/${MAXIMO_DO_COMENTARIO}`}
        />

        <CampoSelecao
          rotulo="Categoria (só você vê)"
          name="categoria"
          value={dados.categoria}
          onChange={(e) => aoMudar({ categoria: lerCategoria(e.target.value) })}
        >
          <OpcoesDeCategoria />
        </CampoSelecao>

        <Botao type="submit" carregando={buscando} className="mt-1 w-full">
          {buscando ? 'Buscando…' : 'Continuar'}
        </Botao>
      </form>
    </div>
  )
}

// --- Passo 2: confirmação ---

interface ConfirmacaoProps {
  destinatario: Titular
  viaPix: boolean
  valor: number
  comentario: string
  categoria: Categoria
  aoVoltar: () => void
  aoConfirmar: () => Promise<void>
}

function Confirmacao({ destinatario, viaPix, valor, comentario, categoria, aoVoltar, aoConfirmar }: ConfirmacaoProps) {
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  // useState só muda na próxima renderização; dois cliques no mesmo instante
  // veriam `enviando` ainda false. O ref muda na hora e barra o segundo clique.
  const emAndamento = useRef(false)

  async function confirmar() {
    if (emAndamento.current) return
    emAndamento.current = true
    setEnviando(true)
    setErro(null)
    try {
      await aoConfirmar()
    } catch (e) {
      setErro(e instanceof ErroDaApi ? e.message : 'Algo deu errado. Tente de novo.')
      setEnviando(false)
      emAndamento.current = false
    }
  }

  return (
    <div className="space-y-5">
      <div className="rounded-xl border border-borda bg-white">
        <div className="border-b border-borda px-6 pt-6 pb-5 text-center">
          <p className="text-sm text-tinta-suave">{viaPix ? 'Você vai enviar um Pix de' : 'Você vai transferir'}</p>
          <p className="mt-1 font-titulo text-4xl font-semibold tracking-[-0.015em]">{formatarMoeda(valor)}</p>
        </div>
        <dl className="divide-y divide-borda px-6 py-2 text-sm">
          <Linha rotulo="Para" valor={destinatario.nome} destaque />
          <Linha rotulo="CPF" valor={destinatario.cpfMascarado} />
          <Linha rotulo="Instituição" valor={destinatario.instituicao} />
          <Linha rotulo="Agência e conta" valor={`${destinatario.agencia} · ${destinatario.conta}`} />
          {comentario && <Linha rotulo="Comentário" valor={comentario} />}
          {categoria !== 'OUTROS' && <Linha rotulo="Categoria" valor={CATEGORIAS[categoria].nome} />}
        </dl>
      </div>

      <p className="text-sm text-tinta-suave">
        Confira o nome antes de confirmar. Depois de enviado, não dá para desfazer
        {comentario && ' nem mudar o comentário'}.
      </p>
      {erro && <Alerta>{erro}</Alerta>}

      <div className="grid grid-cols-2 gap-3">
        <Botao variante="secundario" onClick={aoVoltar} disabled={enviando}>
          Voltar
        </Botao>
        <Botao onClick={confirmar} carregando={enviando}>
          {enviando ? 'Enviando…' : 'Confirmar'}
        </Botao>
      </div>
    </div>
  )
}

function Linha({ rotulo, valor, destaque = false }: { rotulo: string; valor: string; destaque?: boolean }) {
  return (
    <div className="flex justify-between gap-4 py-3">
      <dt className="shrink-0 text-tinta-suave">{rotulo}</dt>
      <dd className={`min-w-0 text-right break-words tabular-nums ${destaque ? 'font-semibold' : 'font-medium'}`}>{valor}</dd>
    </div>
  )
}
