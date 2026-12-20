import { useCallback, useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import type { Conta } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { CampoSenha } from '../../components/CampoSenha'
import { useDados } from '../../hooks/useDados'
import { useEnvio } from '../../hooks/useEnvio'
import { formatarMoeda } from '../../util/formato'

export function Privacidade() {
  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Privacidade" voltarPara="/perfil" />
      <div className="mt-6 space-y-5">
        <BaixarDados />
        <EncerrarConta />
      </div>
    </div>
  )
}

/** Entrega um objeto ao navegador como um arquivo .json para salvar. */
function salvarComoArquivo(conteudo: unknown, nome: string) {
  // Um link comum para a API não serviria: o navegador não mandaria o token.
  // Então buscamos os dados e criamos um endereço temporário que aponta para a memória.
  const blob = new Blob([JSON.stringify(conteudo, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = nome
  link.click()
  // Libera a memória depois que o navegador começou a salvar.
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

function BaixarDados() {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, enviar } = useEnvio()
  const [feito, setFeito] = useState(false)

  function aoBaixar() {
    setFeito(false)
    void enviar({}, async () => {
      salvarComoArquivo(await requisitarAutenticado<unknown>('/perfil/meus-dados'), 'vintem-meus-dados.json')
      setFeito(true)
    })
  }

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <h2 className="text-lg font-semibold">Baixar meus dados</h2>
      <p className="mt-1 text-sm text-tinta-suave">
        Um arquivo JSON com o seu cadastro e todo o histórico da conta. A LGPD garante a você esse acesso.
      </p>
      <div className="mt-5 flex flex-col gap-4">
        {erro && <Alerta>{erro}</Alerta>}
        <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
          <Botao variante="secundario" onClick={aoBaixar} carregando={enviando}>
            {enviando ? 'Preparando…' : 'Baixar meus dados'}
          </Botao>
          <p role="status" className="text-sm font-medium text-verde">
            {feito && 'Arquivo gerado.'}
          </p>
        </div>
      </div>
    </section>
  )
}

function EncerrarConta() {
  const { requisitarAutenticado } = useAuth()
  const [querEncerrar, setQuerEncerrar] = useState(false)
  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Conta>('/conta', { signal: sinal }),
    [requisitarAutenticado],
  )
  const { dados: conta, erro, recarregar } = useDados(buscar)

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <h2 className="text-lg font-semibold">Encerrar conta</h2>
      <ul className="mt-2 list-disc space-y-1 pl-5 text-sm text-tinta-suave">
        <li>Você não consegue mais entrar, e não dá para reabrir a conta.</li>
        <li>Não é possível abrir outra conta com o mesmo CPF.</li>
        <li>Sua foto, suas chaves Pix, seus contatos e as categorias dos seus envios são apagados. O histórico é mantido, porque também faz parte do extrato de outras pessoas.</li>
      </ul>

      <div className="mt-5">
        {conta ? (
          <PodeEncerrar conta={conta} querEncerrar={querEncerrar} aoMudar={setQuerEncerrar} />
        ) : erro ? (
          <div className="flex flex-col items-start gap-3">
            <Alerta>{erro}</Alerta>
            <Botao variante="secundario" onClick={recarregar}>
              Tentar de novo
            </Botao>
          </div>
        ) : (
          <div className="h-12 w-44 animate-pulse rounded-lg bg-fundo" role="status">
            <span className="sr-only">Carregando…</span>
          </div>
        )}
      </div>
    </section>
  )
}

interface PodeEncerrarProps {
  conta: Conta
  querEncerrar: boolean
  aoMudar: (quer: boolean) => void
}

/** O que mostrar depende da conta: com saldo ou bloqueada, o botão nem aparece. */
function PodeEncerrar({ conta, querEncerrar, aoMudar }: PodeEncerrarProps) {
  if (conta.status === 'BLOQUEADA') {
    return <Alerta tipo="info">Sua conta está bloqueada e não pode ser encerrada no momento.</Alerta>
  }
  if (conta.saldo !== 0) {
    return (
      <Alerta tipo="info">
        Para encerrar, o saldo precisa estar zerado. Você ainda tem {formatarMoeda(conta.saldo)}.{' '}
        <Link to="/transferir" className="font-semibold text-azul hover:underline">
          Transferir
        </Link>
      </Alerta>
    )
  }
  if (!querEncerrar) {
    return (
      <Botao variante="secundario" onClick={() => aoMudar(true)}>
        Quero encerrar a conta
      </Botao>
    )
  }
  return <ConfirmarEncerramento aoCancelar={() => aoMudar(false)} />
}

function ConfirmarEncerramento({ aoCancelar }: { aoCancelar: () => void }) {
  const { encerrarConta } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [senha, setSenha] = useState('')

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    // Deu certo: a sessão vira "anonimo" e a RotaProtegida leva para /entrar, com o aviso.
    void enviar({ senha: senha ? undefined : 'Informe a senha.' }, () => encerrarConta(senha))
  }

  return (
    <form onSubmit={aoEnviar} noValidate className="flex flex-col gap-5 border-t border-borda pt-5">
      {erro && <Alerta>{erro}</Alerta>}
      <CampoSenha
        rotulo="Confirme com a sua senha"
        name="senha"
        autoComplete="current-password"
        autoFocus
        value={senha}
        onChange={(e) => {
          setSenha(e.target.value)
          limparErro('senha')
        }}
        erro={erros.senha}
      />
      <div className="flex flex-wrap gap-3">
        <Botao type="submit" variante="perigo" carregando={enviando}>
          {enviando ? 'Encerrando…' : 'Encerrar minha conta'}
        </Botao>
        <Botao type="button" variante="secundario" onClick={aoCancelar} disabled={enviando}>
          Cancelar
        </Botao>
      </div>
    </form>
  )
}
