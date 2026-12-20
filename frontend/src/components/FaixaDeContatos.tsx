import { useState, type SubmitEvent } from 'react'
import type { Contato, Contatos } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { useEnvio } from '../hooks/useEnvio'
import { Alerta } from './Alerta'
import { Avatar } from './Avatar'
import { Botao } from './Botao'
import { CampoTexto } from './CampoTexto'

interface FaixaDeContatosProps {
  contatos: Contatos
  /** O destino preenchido agora, para destacar quem foi escolhido. */
  contaEscolhida?: string
  aoEscolher: (conta: string) => void
  /** Um contato foi renomeado ou excluído: hora de buscar a lista de novo. */
  aoMudar: () => void
}

/** Contatos salvos e, depois deles, os últimos para quem a pessoa transferiu. */
export function FaixaDeContatos({ contatos, contaEscolhida, aoEscolher, aoMudar }: FaixaDeContatosProps) {
  const { salvos, recentes } = contatos
  const [editando, setEditando] = useState(false)
  if (salvos.length === 0 && recentes.length === 0) return null

  return (
    <section aria-labelledby="titulo-contatos">
      <div className="flex items-baseline justify-between gap-4">
        <h2 id="titulo-contatos" className="font-sans text-sm font-medium tracking-normal">
          {salvos.length === 0 ? 'Recentes' : 'Contatos'}
        </h2>
        {salvos.length > 0 && (
          <button
            type="button"
            onClick={() => setEditando((e) => !e)}
            className="text-sm font-semibold text-azul hover:underline"
          >
            {editando ? 'Concluir' : 'Editar'}
            <span className="sr-only"> contatos</span>
          </button>
        )}
      </div>

      {editando && salvos.length > 0 ? (
        <ul className="mt-2 divide-y divide-borda rounded-xl border border-borda bg-white px-4">
          {salvos.map((contato) => (
            <ContatoEditavel key={contato.id} contato={contato} aoMudar={aoMudar} />
          ))}
        </ul>
      ) : (
        // Rola para o lado quando não cabe; -mx e px deixam os itens chegarem à borda da tela no celular.
        // relative: os textos sr-only são "absolute", e sem isto escapariam da faixa e alargariam a página.
        <ul className="relative -mx-5 mt-2 flex gap-1 overflow-x-auto px-4 pb-1 sm:-mx-1 sm:px-0">
          {salvos.map(({ id, apelido, nome, conta }) => (
            <Atalho key={id} rotulo={apelido ?? nome} conta={conta} escolhido={conta === contaEscolhida} aoEscolher={aoEscolher} />
          ))}
          {salvos.length > 0 && recentes.length > 0 && <li aria-hidden="true" className="mx-1 my-2 w-px shrink-0 bg-borda" />}
          {recentes.map(({ nome, conta }) => (
            <Atalho key={conta} rotulo={nome} conta={conta} recente escolhido={conta === contaEscolhida} aoEscolher={aoEscolher} />
          ))}
        </ul>
      )}
    </section>
  )
}

interface AtalhoProps {
  rotulo: string
  conta: string
  recente?: boolean
  escolhido: boolean
  aoEscolher: (conta: string) => void
}

function Atalho({ rotulo, conta, recente = false, escolhido, aoEscolher }: AtalhoProps) {
  return (
    <li className="shrink-0">
      <button
        type="button"
        onClick={() => aoEscolher(conta)}
        aria-pressed={escolhido}
        className={`flex w-21 flex-col items-center gap-1.5 rounded-lg px-1 py-2 text-center transition-colors ${
          escolhido ? 'bg-azul-claro' : 'hover:bg-white'
        }`}
      >
        <Avatar nome={rotulo} tom={recente ? 'azul' : 'cobre'} className="size-12 text-base" />
        <span className="line-clamp-2 text-xs leading-tight font-medium break-words">{rotulo}</span>
        {recente && <span className="sr-only">, recente</span>}
      </button>
    </li>
  )
}

function ContatoEditavel({ contato, aoMudar }: { contato: Contato; aoMudar: () => void }) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [modo, setModo] = useState<'ver' | 'renomear' | 'excluir'>('ver')
  const [apelido, setApelido] = useState(contato.apelido ?? '')
  const caminho = `/contatos/${contato.id}`
  const acao = 'h-9 rounded-md px-2.5 text-sm font-semibold text-azul hover:bg-azul-claro disabled:opacity-60'

  function aoRenomear(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar({}, async () => {
      await requisitarAutenticado<Contato>(caminho, { method: 'PUT', corpo: { apelido } })
      setModo('ver')
      aoMudar()
    })
  }

  function aoExcluir() {
    void enviar({}, async () => {
      await requisitarAutenticado<void>(caminho, { method: 'DELETE' })
      aoMudar()
    })
  }

  return (
    <li className="py-3">
      <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-2">
        <div className="min-w-0">
          <p className="font-medium break-words">{contato.apelido ?? contato.nome}</p>
          <p className="text-sm text-tinta-suave tabular-nums">
            {contato.apelido && `${contato.nome} · `}
            {contato.conta}
          </p>
        </div>
        {modo === 'ver' && (
          <div className="-mr-2.5 flex">
            <button type="button" className={acao} onClick={() => setModo('renomear')}>
              Renomear<span className="sr-only"> {contato.apelido ?? contato.nome}</span>
            </button>
            <button type="button" className={acao} onClick={() => setModo('excluir')}>
              Excluir<span className="sr-only"> {contato.apelido ?? contato.nome}</span>
            </button>
          </div>
        )}
        {modo === 'excluir' && (
          <div className="-mr-2.5 flex">
            <button type="button" disabled={enviando} className={acao.replace('text-azul', 'text-erro')} onClick={aoExcluir}>
              Confirmar exclusão
            </button>
            <button type="button" disabled={enviando} className={acao} onClick={() => setModo('ver')}>
              Cancelar
            </button>
          </div>
        )}
      </div>

      {erro && (
        <div className="mt-3">
          <Alerta>{erro}</Alerta>
        </div>
      )}
      {modo === 'renomear' && (
        <form onSubmit={aoRenomear} noValidate className="mt-3 flex flex-col gap-3">
          <CampoTexto
            rotulo="Apelido"
            name="apelido"
            autoComplete="off"
            autoFocus
            maxLength={40}
            value={apelido}
            onChange={(e) => {
              setApelido(e.target.value)
              limparErro('apelido')
            }}
            erro={erros.apelido}
            dica="Deixe vazio para mostrar o nome do titular."
          />
          <div className="flex gap-3">
            <Botao type="submit" carregando={enviando}>
              Salvar
            </Botao>
            <Botao type="button" variante="secundario" disabled={enviando} onClick={() => setModo('ver')}>
              Cancelar
            </Botao>
          </div>
        </form>
      )}
    </li>
  )
}
