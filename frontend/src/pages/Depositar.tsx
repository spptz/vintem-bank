import { useCallback, useRef, useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import { ErroDaApi } from '../api/cliente'
import type { ComprovanteDeposito, Conta } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoDinheiro } from '../components/CampoDinheiro'
import { CartaoComprovante } from '../components/CartaoComprovante'
import { SaldoDisponivel } from '../components/SaldoDisponivel'
import { useDados } from '../hooks/useDados'
import { novaChaveDeIdempotencia } from '../util/conta'

const MAXIMO_EM_CENTAVOS = 10_000_00

/** Depósito simulado: dinheiro fictício entra na própria conta, para poder testar o app. */
export function Depositar() {
  const { requisitarAutenticado } = useAuth()
  const [centavos, setCentavos] = useState(0)
  const [erroDoCampo, setErroDoCampo] = useState<string>()
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [comprovante, setComprovante] = useState<ComprovanteDeposito | null>(null)
  // A chave vale para ESTE valor: reenviar (ex.: depois de um erro de rede) repete a chave;
  // mudar o valor descarta a chave, porque aí é outro depósito.
  const [chave, setChave] = useState<string | null>(null)
  // Trava imediata contra envio duplo (o `enviando` do useState só vale no próximo render).
  const emAndamento = useRef(false)

  const buscarConta = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Conta>('/conta', { signal: sinal }),
    [requisitarAutenticado],
  )
  const saldo = useDados(buscarConta)

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    setErro(null)
    if (centavos <= 0) return setErroDoCampo('Informe um valor maior que zero.')
    if (centavos > MAXIMO_EM_CENTAVOS) return setErroDoCampo('O depósito máximo é de R$ 10.000,00.')

    if (emAndamento.current) return
    emAndamento.current = true
    const chaveDoPedido = chave ?? novaChaveDeIdempotencia()
    setChave(chaveDoPedido)
    setEnviando(true)
    try {
      const resposta = await requisitarAutenticado<ComprovanteDeposito>('/depositos', {
        method: 'POST',
        corpo: { valor: centavos / 100 },
        headers: { 'Idempotency-Key': chaveDoPedido },
      })
      setComprovante(resposta)
    } catch (e) {
      setErro(e instanceof ErroDaApi ? e.message : 'Algo deu errado. Tente de novo.')
    } finally {
      setEnviando(false)
      emAndamento.current = false
    }
  }

  function novoDeposito() {
    setCentavos(0)
    setChave(null)
    setComprovante(null)
    saldo.recarregar()
  }

  if (comprovante) {
    return (
      <div className="space-y-4">
        <CartaoComprovante comprovante={comprovante} titulo="Depósito feito" sucesso />
        <div className="grid grid-cols-2 gap-3">
          <Botao variante="secundario" onClick={novoDeposito}>
            Novo depósito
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

  return (
    <form onSubmit={aoEnviar} noValidate className="flex flex-col gap-5">
      <SaldoDisponivel conta={saldo.dados} carregando={saldo.carregando} />
      <Alerta tipo="info">Depósito simulado: o dinheiro é fictício e serve só para testar o Vintém Bank.</Alerta>
      {erro && <Alerta>{erro}</Alerta>}

      <CampoDinheiro
        rotulo="Valor"
        autoFocus
        centavos={centavos}
        aoMudar={(novo) => {
          setCentavos(novo)
          setChave(null)
          setErroDoCampo(undefined)
        }}
        erro={erroDoCampo}
        dica="Até R$ 10.000,00 por depósito."
      />

      <Botao type="submit" carregando={enviando} className="mt-1 w-full">
        {enviando ? 'Depositando…' : 'Depositar'}
      </Botao>
    </form>
  )
}
