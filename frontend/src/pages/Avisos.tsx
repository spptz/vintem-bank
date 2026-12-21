import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation } from 'react-router'
import type { Notificacao, Notificacoes, TipoNotificacao } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { useAvisos } from '../avisos/useAvisos'
import { AvisosNoAparelho } from '../components/AvisosNoAparelho'
import { Botao } from '../components/Botao'
import { IconeEntrada, IconeEscudo, IconeOlho, IconeOlhoFechado, IconeSaida } from '../components/Icones'
import { Spinner } from '../components/Spinner'
import { useDados } from '../hooks/useDados'
import { useSaldoOculto } from '../hooks/useSaldoOculto'
import { formatarDataHora, formatarMoeda, formatarMovimento } from '../util/formato'

/** Para onde leva o "Não foi você?" de cada aviso de segurança, e o que a pessoa vai fazer lá. */
const NAO_FOI_VOCE: Partial<Record<TipoNotificacao, { para: string; acao: string }>> = {
  NOVO_LOGIN: { para: '/perfil/seguranca', acao: 'troque a senha' },
  SENHA_ALTERADA: { para: '/perfil/seguranca', acao: 'troque a senha' },
  EMAIL_ALTERADO: { para: '/perfil/seguranca', acao: 'troque a senha' },
  AUMENTO_DE_LIMITE_PEDIDO: { para: '/perfil/pix', acao: 'cancele o aumento' },
  LIMITE_AUMENTADO: { para: '/perfil/pix', acao: 'diminua o limite' },
  CHAVE_PIX_CADASTRADA: { para: '/perfil/pix', acao: 'confira suas chaves' },
  CHAVE_PIX_EXCLUIDA: { para: '/perfil/pix', acao: 'confira suas chaves' },
}

export function Avisos() {
  const { requisitarAutenticado } = useAuth()
  const { zerar } = useAvisos()
  const [oculto, setOculto] = useSaldoOculto()
  const [pagina, setPagina] = useState(1)
  // As páginas já carregadas. "Ver mais" acrescenta a próxima no fim, sem recarregar as anteriores.
  const [anteriores, setAnteriores] = useState<Notificacao[]>([])

  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Notificacoes>(`/notificacoes?pagina=${pagina}`, { signal: sinal }),
    [requisitarAutenticado, pagina],
  )
  const { dados, erro, carregando, recarregar } = useDados(buscar)
  const itens = pagina === 1 || !dados ? (dados?.itens ?? []) : [...anteriores, ...dados.itens]

  // Ao abrir a tela, tudo o que apareceu nela passa a contar como visto. Só uma vez: o ref lembra.
  const marcou = useRef(false)
  useEffect(() => {
    if (marcou.current || !dados || dados.itens.length === 0) return
    marcou.current = true
    const maior = Math.max(...dados.itens.map((n) => n.id))
    requisitarAutenticado<void>('/notificacoes/lidas', { method: 'PUT', corpo: { ate: maior } })
      .then(zerar)
      .catch(() => {
        // Se falhar, continuam não lidas e o número volta na próxima checagem. Nada se perde.
      })
  }, [dados, requisitarAutenticado, zerar])

  function verMais() {
    setAnteriores(itens)
    setPagina((p) => p + 1)
  }

  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <div className="flex items-center justify-between">
        <h1 className="text-3xl font-semibold">Notificações</h1>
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
      <p className="mt-1 text-sm text-tinta-suave">As dos últimos 90 dias.</p>

      <AvisosNoAparelho />

      <section className="mt-5 rounded-xl border border-borda bg-white" aria-busy={carregando}>
        {erro && !dados ? (
          <div className="p-6 text-center">
            <p className="font-medium">{erro}</p>
            <Botao variante="secundario" onClick={recarregar} className="mt-4">
              Tentar de novo
            </Botao>
          </div>
        ) : !dados ? (
          <div className="flex justify-center py-12 text-azul" role="status">
            <Spinner className="size-6" />
            <span className="sr-only">Carregando notificações…</span>
          </div>
        ) : itens.length === 0 ? (
          <div className="px-6 py-10 text-center">
            <p className="font-medium">Nenhuma notificação por aqui</p>
            <p className="mt-1 text-sm text-tinta-suave">
              Quando chegar dinheiro ou algo mudar na segurança da conta, você fica sabendo aqui.
            </p>
          </div>
        ) : (
          <ul className="divide-y divide-borda px-5">
            {itens.map((aviso) => (
              <Aviso key={aviso.id} aviso={aviso} oculto={oculto} />
            ))}
          </ul>
        )}
      </section>

      {dados && pagina < dados.totalPaginas && (
        <Botao variante="secundario" onClick={verMais} carregando={carregando} className="mt-4 w-full">
          Ver mais antigas
        </Botao>
      )}
      {erro && dados && <p role="alert" className="mt-3 text-sm text-erro">{erro}</p>}
    </div>
  )
}

function Aviso({ aviso, oculto }: { aviso: Notificacao; oculto: boolean }) {
  const naoFoiVoce = NAO_FOI_VOCE[aviso.tipo]
  const location = useLocation()
  const novo = !aviso.lida
  // O único aviso de dinheiro que sai da conta: o estorno de algo que a pessoa tinha recebido.
  const saiu = aviso.tipo === 'ESTORNO_DEBITADO'

  return (
    <li className="flex gap-3 py-4">
      <span
        className={`grid size-10 shrink-0 place-items-center rounded-full ${
          aviso.seguranca ? 'bg-cobre-claro text-cobre-escuro' : saiu ? 'bg-fundo text-tinta-suave' : 'bg-verde/10 text-verde'
        }`}
      >
        {aviso.seguranca ? <IconeEscudo /> : saiu ? <IconeSaida /> : <IconeEntrada />}
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline justify-between gap-3">
          <p className={novo ? 'font-semibold' : 'font-medium'}>
            {novo && (
              <>
                <span aria-hidden="true" className="mr-1.5 inline-block size-2 -translate-y-px rounded-full bg-azul" />
                <span className="sr-only">Novo: </span>
              </>
            )}
            {aviso.titulo}
          </p>
          {aviso.valor !== null && (
            <p className={`shrink-0 font-semibold tabular-nums ${aviso.seguranca || saiu ? '' : 'text-verde'}`}>
              {oculto ? '••••' : aviso.seguranca ? formatarMoeda(aviso.valor) : formatarMovimento(aviso.valor, !saiu)}
            </p>
          )}
        </div>
        <p className="text-sm text-tinta-suave">{aviso.mensagem}</p>
        <p className="mt-0.5 text-xs text-tinta-suave">{formatarDataHora(aviso.dataHora)}</p>
        {aviso.transacaoId !== null && (
          <Link
            to={`/comprovantes/${aviso.transacaoId}`}
            state={{ de: location }} // o "Voltar" do comprovante volta para cá
            className="mt-1.5 inline-block text-sm font-semibold text-azul hover:underline">
            Ver comprovante
          </Link>
        )}
        {naoFoiVoce && (
          <p className="mt-1.5 text-sm">
            Não foi você?{' '}
            <Link to={naoFoiVoce.para} className="font-semibold text-azul hover:underline">
              {naoFoiVoce.acao[0].toUpperCase() + naoFoiVoce.acao.slice(1)}
            </Link>
          </p>
        )}
      </div>
    </li>
  )
}
