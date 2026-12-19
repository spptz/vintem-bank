import { useCallback, useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import type { Conta, ExtratoResponse } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { useFoto } from '../auth/useFoto'
import { Alerta } from '../components/Alerta'
import { Avatar } from '../components/Avatar'
import { IconeExtrato, IconeOlho, IconeOlhoFechado, IconeSair, IconeTransferir } from '../components/Icones'
import { LinhaDeLancamento } from '../components/LinhaDeLancamento'
import { Logo } from '../components/Logo'
import { useDados } from '../hooks/useDados'
import { useSaldoOculto } from '../hooks/useSaldoOculto'
import { diaEmBrasilia, formatarDataHora, formatarMoeda, saudacao, umAnoAntes } from '../util/formato'

const QUANTOS_LANCAMENTOS = 5
const OCULTO = 'R$ ••••••'

export function Inicio() {
  const { estado, sair, requisitarAutenticado } = useAuth()
  const [saldoOculto, setSaldoOculto] = useSaldoOculto()
  const foto = useFoto()
  const [saindo, setSaindo] = useState(false)

  // useCallback mantém a mesma função entre renders; sem ele, useDados
  // veria uma "nova" busca a cada render e buscaria sem parar.
  const buscarConta = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Conta>('/conta', { signal: sinal }),
    [requisitarAutenticado],
  )
  const buscarLancamentos = useCallback(
    (sinal: AbortSignal) => {
      // Os mais recentes do último ano (o maior período que a API aceita).
      const inicio = umAnoAntes(diaEmBrasilia())
      return requisitarAutenticado<ExtratoResponse>(`/extrato?inicio=${inicio}&tamanho=${QUANTOS_LANCAMENTOS}`, {
        signal: sinal,
      })
    },
    [requisitarAutenticado],
  )
  const conta = useDados(buscarConta)
  const extrato = useDados(buscarLancamentos)

  if (estado.fase !== 'autenticado') return null
  const primeiroNome = estado.usuario.nome.split(' ')[0]
  const { agencia, numero } = estado.conta

  async function aoSair() {
    setSaindo(true)
    await sair()
  }

  return (
    <div className="lg:space-y-6">
      {/* Saldo */}
      <section className="bg-marinho px-5 pt-5 pb-20 text-white sm:px-8 lg:rounded-2xl lg:p-8">
        <div className="flex items-center justify-between lg:hidden">
          <Logo claro />
          <button
            type="button"
            onClick={aoSair}
            disabled={saindo}
            className="flex h-10 items-center gap-2 rounded-lg px-3 text-sm font-medium text-sobre-marinho hover:bg-white/10 hover:text-white"
          >
            <IconeSair className="size-4" />
            Sair
          </button>
        </div>

        <h1 className="mt-7 text-2xl font-semibold lg:mt-0">
          <Link to="/perfil" className="inline-flex items-center gap-3 rounded-lg hover:underline hover:decoration-cobre hover:underline-offset-4">
            <Avatar nome={estado.usuario.nome} foto={foto} className="size-10 text-sm lg:hidden" />
            <span>
              {saudacao()}, {primeiroNome}
              <span className="sr-only">. Abrir meu perfil</span>
            </span>
          </Link>
        </h1>

        <div className="mt-6 flex items-center gap-1">
          <p className="text-sm text-sobre-marinho">Saldo disponível</p>
          <button
            type="button"
            onClick={() => setSaldoOculto((o) => !o)}
            aria-pressed={saldoOculto}
            aria-label="Ocultar valores"
            className="grid size-9 place-items-center rounded-full text-sobre-marinho hover:bg-white/10 hover:text-white"
          >
            {saldoOculto ? <IconeOlhoFechado /> : <IconeOlho />}
          </button>
        </div>

        <div className="mt-1 min-h-12" aria-live="polite">
          {conta.carregando && !conta.dados ? (
            <div className="h-11 w-56 animate-pulse rounded-lg bg-white/10" role="status">
              <span className="sr-only">Carregando saldo…</span>
            </div>
          ) : conta.erro && !conta.dados ? (
            <ErroEmLinha mensagem="Não foi possível carregar o saldo." aoTentar={conta.recarregar} claro />
          ) : conta.dados ? (
            <p className="font-titulo text-[40px] leading-tight font-semibold tracking-[-0.015em]">
              {saldoOculto ? OCULTO : formatarMoeda(conta.dados.saldo)}
            </p>
          ) : null}
        </div>

        <p className="mt-3 text-sm text-sobre-marinho tabular-nums">
          Agência {agencia} · Conta {numero}
        </p>
      </section>

      {/* Atalhos */}
      <div className="relative -mt-12 grid grid-cols-2 gap-3 px-5 sm:px-8 lg:mt-0 lg:px-0">
        <Atalho para="/transferir" icone={<IconeTransferir />} rotulo="Transferir" />
        <Atalho para="/extrato" icone={<IconeExtrato />} rotulo="Extrato" />
      </div>

      {conta.dados?.status === 'ATIVA' && conta.dados.saldo === 0 && (
        <div className="mt-6 px-5 sm:px-8 lg:mt-0 lg:px-0">
          <Link
            to="/transferir?aba=depositar"
            className="flex items-center justify-between gap-4 rounded-xl border border-cobre/40 bg-cobre-claro px-5 py-4 transition-colors hover:border-cobre"
          >
            <span>
              <span className="block font-semibold">Sua conta está zerada</span>
              <span className="block text-sm text-tinta-suave">Faça um depósito simulado para começar a testar.</span>
            </span>
            <span className="shrink-0 font-semibold text-azul">Depositar</span>
          </Link>
        </div>
      )}

      {conta.dados?.status === 'BLOQUEADA' && (
        <div className="mt-6 px-5 sm:px-8 lg:mt-0 lg:px-0">
          <Alerta tipo="info">Sua conta está bloqueada: você pode consultar, mas não pode movimentar.</Alerta>
        </div>
      )}

      {/* Últimos lançamentos */}
      <section className="mx-5 mt-6 rounded-xl border border-borda bg-white sm:mx-8 lg:mx-0 lg:mt-0">
        <div className="flex items-center justify-between px-5 pt-5 pb-2">
          <h2 className="text-lg font-semibold">Últimos lançamentos</h2>
          <Link to="/extrato" className="text-sm font-semibold text-azul hover:underline">
            Ver extrato
          </Link>
        </div>

        {extrato.carregando && !extrato.dados ? (
          <EsqueletoDaLista />
        ) : extrato.erro && !extrato.dados ? (
          <div className="px-5 pb-6">
            <ErroEmLinha mensagem="Não foi possível carregar os lançamentos." aoTentar={extrato.recarregar} />
          </div>
        ) : extrato.dados && extrato.dados.itens.length === 0 ? (
          <div className="px-5 pt-4 pb-8 text-center">
            <p className="font-medium">Nenhum lançamento ainda</p>
            <p className="mt-1 text-sm text-tinta-suave">Depósitos e transferências vão aparecer aqui.</p>
          </div>
        ) : extrato.dados ? (
          <ul className="divide-y divide-borda px-5 pb-2">
            {extrato.dados.itens.map((item) => (
              <LinhaDeLancamento
                key={item.lancamentoId}
                item={item}
                detalhe={formatarDataHora(item.dataHora)}
                oculto={saldoOculto}
              />
            ))}
          </ul>
        ) : null}
      </section>
    </div>
  )
}

function Atalho({ para, icone, rotulo }: { para: string; icone: ReactNode; rotulo: string }) {
  return (
    <Link
      to={para}
      className="flex items-center gap-3 rounded-xl border border-borda bg-white p-4 shadow-sm transition-colors hover:border-azul/40"
    >
      <span className="grid size-10 place-items-center rounded-full bg-azul-claro text-azul">{icone}</span>
      <span className="font-semibold">{rotulo}</span>
    </Link>
  )
}

function EsqueletoDaLista() {
  return (
    <ul className="px-5 pb-2" role="status" aria-label="Carregando lançamentos">
      {[1, 2, 3].map((i) => (
        <li key={i} className="flex animate-pulse items-center gap-3 py-3.5">
          <span className="size-10 rounded-full bg-fundo" />
          <span className="flex-1 space-y-2">
            <span className="block h-3.5 w-2/3 rounded bg-fundo" />
            <span className="block h-3 w-1/3 rounded bg-fundo" />
          </span>
          <span className="h-3.5 w-20 rounded bg-fundo" />
        </li>
      ))}
    </ul>
  )
}

function ErroEmLinha({ mensagem, aoTentar, claro = false }: { mensagem: string; aoTentar: () => void; claro?: boolean }) {
  return (
    <div role="alert" className={`flex flex-wrap items-center gap-x-3 gap-y-1 text-sm ${claro ? 'text-sobre-marinho' : 'text-erro'}`}>
      <span>{mensagem}</span>
      <button
        type="button"
        onClick={aoTentar}
        className={`font-semibold underline underline-offset-2 ${claro ? 'text-white' : 'text-azul'}`}
      >
        Tentar de novo
      </button>
    </div>
  )
}
