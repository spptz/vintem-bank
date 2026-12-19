import { useCallback, useRef, useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import { ErroDaApi } from '../api/cliente'
import type { ComprovanteTransferencia, Conta, Titular } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoDinheiro } from '../components/CampoDinheiro'
import { CampoTexto } from '../components/CampoTexto'
import { CartaoComprovante } from '../components/CartaoComprovante'
import { SaldoDisponivel } from '../components/SaldoDisponivel'
import { useDados } from '../hooks/useDados'
import { CONTA_DE_DEMONSTRACAO, contaValida, formatarConta, novaChaveDeIdempotencia } from '../util/conta'
import { formatarMoeda } from '../util/formato'

/**
 * Em que passo do fluxo estamos. Cada passo carrega só o que precisa:
 * a confirmação já tem o destinatário e a chave; o comprovante, a resposta da API.
 */
type Passo =
  | { passo: 'formulario' }
  | { passo: 'confirmacao'; destinatario: Titular; chave: string }
  | { passo: 'comprovante'; comprovante: ComprovanteTransferencia }

export function Transferir() {
  const { requisitarAutenticado } = useAuth()
  const [passo, setPasso] = useState<Passo>({ passo: 'formulario' })

  // O formulário mora aqui (e não dentro do passo 1) para sobreviver ao "Voltar"
  // da confirmação: a pessoa volta e encontra o que digitou.
  const [conta, setConta] = useState('')
  const [centavos, setCentavos] = useState(0)

  const buscarConta = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Conta>('/conta', { signal: sinal }),
    [requisitarAutenticado],
  )
  const saldo = useDados(buscarConta)

  function recomecar() {
    setConta('')
    setCentavos(0)
    setPasso({ passo: 'formulario' })
    saldo.recarregar()
  }

  if (passo.passo === 'comprovante') {
    return (
      <div className="space-y-4">
        <CartaoComprovante comprovante={passo.comprovante} titulo="Transferência feita" sucesso />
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
      <Confirmacao
        destinatario={passo.destinatario}
        valor={centavos / 100}
        aoVoltar={() => setPasso({ passo: 'formulario' })}
        aoConfirmar={async () => {
          const comprovante = await requisitarAutenticado<ComprovanteTransferencia>('/transferencias', {
            method: 'POST',
            corpo: { contaDestino: passo.destinatario.conta, valor: centavos / 100 },
            headers: { 'Idempotency-Key': passo.chave },
          })
          setPasso({ passo: 'comprovante', comprovante })
        }}
      />
    )
  }

  return (
    <Formulario
      conta={conta}
      centavos={centavos}
      saldo={saldo.dados}
      carregandoSaldo={saldo.carregando}
      aoMudarConta={setConta}
      aoMudarValor={setCentavos}
      aoBuscarDestinatario={(numero, sinal) =>
        requisitarAutenticado<Titular>(`/contas/${encodeURIComponent(numero)}`, { signal: sinal })
      }
      // Uma chave nova a cada ida para a confirmação: reenviar a MESMA confirmação
      // repete a chave (sem cobrar duas vezes); uma transferência nova tem outra.
      aoContinuar={(destinatario) => setPasso({ passo: 'confirmacao', destinatario, chave: novaChaveDeIdempotencia() })}
    />
  )
}

// --- Passo 1: formulário ---

interface FormularioProps {
  conta: string
  centavos: number
  saldo?: Conta
  carregandoSaldo: boolean
  aoMudarConta: (conta: string) => void
  aoMudarValor: (centavos: number) => void
  aoBuscarDestinatario: (numero: string, sinal?: AbortSignal) => Promise<Titular>
  aoContinuar: (destinatario: Titular) => void
}

function Formulario(props: FormularioProps) {
  const { conta, centavos, saldo } = props
  const [erros, setErros] = useState<{ conta?: string; valor?: string }>({})
  const [erro, setErro] = useState<string | null>(null)
  const [buscando, setBuscando] = useState(false)

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const encontrados: typeof erros = {}
    if (!conta) encontrados.conta = 'Informe a conta de quem vai receber.'
    else if (!contaValida(conta)) encontrados.conta = 'Número de conta inválido. Confira os 7 dígitos.'
    if (centavos <= 0) encontrados.valor = 'Informe um valor maior que zero.'
    else if (saldo && centavos > Math.round(saldo.saldo * 100)) encontrados.valor = 'Saldo insuficiente.'
    setErros(encontrados)
    setErro(null)
    if (Object.keys(encontrados).length > 0) return

    setBuscando(true)
    try {
      props.aoContinuar(await props.aoBuscarDestinatario(conta))
    } catch (e) {
      // 404 (não existe) e 422 (sua própria conta, conta que não recebe) são sobre o campo conta.
      if (e instanceof ErroDaApi && (e.status === 404 || e.status === 422)) setErros({ conta: e.message })
      else setErro(e instanceof ErroDaApi ? e.message : 'Algo deu errado. Tente de novo.')
      setBuscando(false)
    }
  }

  return (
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
                props.aoMudarValor(Math.round(saldo.saldo * 100))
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
          rotulo="Conta de destino"
          name="conta"
          inputMode="numeric"
          autoComplete="off"
          placeholder="000000-0"
          autoFocus
          value={conta}
          onChange={(e) => {
            props.aoMudarConta(formatarConta(e.target.value))
            setErros((atual) => ({ ...atual, conta: undefined }))
          }}
          erro={erros.conta}
          dica="Agência 0001, Vintém Bank."
        />
        {conta !== CONTA_DE_DEMONSTRACAO && (
          <p className="mt-1 text-sm text-tinta-suave">
            Não tem para quem enviar?{' '}
            <button
              type="button"
              onClick={() => {
                props.aoMudarConta(CONTA_DE_DEMONSTRACAO)
                setErros((atual) => ({ ...atual, conta: undefined }))
              }}
              className="font-semibold text-azul hover:underline"
            >
              Usar a conta de demonstração
            </button>
          </p>
        )}
      </div>
      <CampoDinheiro
        rotulo="Valor"
        centavos={centavos}
        aoMudar={(novo) => {
          props.aoMudarValor(novo)
          setErros((atual) => ({ ...atual, valor: undefined }))
        }}
        erro={erros.valor}
        dica="Entre 20h e 6h, a soma das transferências da noite pode chegar a R$ 10.000,00."
      />

      <Botao type="submit" carregando={buscando} className="mt-1 w-full">
        {buscando ? 'Buscando conta…' : 'Continuar'}
      </Botao>
    </form>
  )
}

// --- Passo 2: confirmação ---

interface ConfirmacaoProps {
  destinatario: Titular
  valor: number
  aoVoltar: () => void
  aoConfirmar: () => Promise<void>
}

function Confirmacao({ destinatario, valor, aoVoltar, aoConfirmar }: ConfirmacaoProps) {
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
          <p className="text-sm text-tinta-suave">Você vai transferir</p>
          <p className="mt-1 font-titulo text-4xl font-semibold tracking-[-0.015em]">{formatarMoeda(valor)}</p>
        </div>
        <dl className="divide-y divide-borda px-6 py-2 text-sm">
          <Linha rotulo="Para" valor={destinatario.nome} destaque />
          <Linha rotulo="CPF" valor={destinatario.cpfMascarado} />
          <Linha rotulo="Instituição" valor={destinatario.instituicao} />
          <Linha rotulo="Agência e conta" valor={`${destinatario.agencia} · ${destinatario.conta}`} />
        </dl>
      </div>

      <p className="text-sm text-tinta-suave">Confira o nome antes de confirmar. Transferências não podem ser desfeitas.</p>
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
      <dt className="text-tinta-suave">{rotulo}</dt>
      <dd className={`text-right tabular-nums ${destaque ? 'font-semibold' : 'font-medium'}`}>{valor}</dd>
    </div>
  )
}
