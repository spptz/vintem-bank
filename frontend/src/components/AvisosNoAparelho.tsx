import { useEffect, useState } from 'react'
import { ErroDaApi } from '../api/cliente'
import { useAuth } from '../auth/useAuth'
import { desligar, estadoInicial, inscricaoAtual, ligar, type EstadoDoPush } from '../util/push'
import { Botao } from './Botao'
import { IconeSino } from './Icones'

const EXPLICACAO: Record<Exclude<EstadoDoPush, 'ligado' | 'desligado'>, string> = {
  'sem-suporte': 'Este navegador não recebe notificações fora do site.',
  'ios-fora-do-app':
    'No iPhone, as notificações chegam pelo app: no Safari, toque em Compartilhar e depois em "Adicionar à Tela de Início". Abra o Vintém por lá e ative aqui.',
  bloqueado: 'As notificações estão bloqueadas para este site. Libere nas configurações do navegador e volte aqui.',
}

/** Traduz o erro do navegador numa frase que diz o que fazer. */
function explicar(erro: unknown): string {
  if (erro instanceof ErroDaApi) return erro.message
  // AbortError: o navegador não conseguiu falar com o serviço de push dele (Google, Apple...).
  if (erro instanceof DOMException && erro.name === 'AbortError') {
    if ('brave' in navigator) {
      return 'O Brave vem com as notificações desligadas. Em brave://settings/privacy, ligue "Usar os serviços do Google para mensagens push" e tente de novo.'
    }
    return 'Este navegador não conseguiu se conectar ao serviço de notificações. Tente no Chrome, Edge, Firefox ou Safari, fora de outros aplicativos.'
  }
  return 'Não foi possível mudar agora. Tente de novo.'
}

/** Liga e desliga os avisos neste aparelho. Cada celular e cada computador escolhe por si. */
export function AvisosNoAparelho() {
  const { requisitarAutenticado } = useAuth()
  const [estado, setEstado] = useState<EstadoDoPush | 'verificando'>(estadoInicial)
  const [chave, setChave] = useState<string | null>(null)
  const [mexendo, setMexendo] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  // Descobre se este aparelho já está inscrito, e busca a chave antes do clique (veja ligar()).
  useEffect(() => {
    if (estadoInicial() !== 'verificando') return
    let ativo = true
    Promise.all([inscricaoAtual(), requisitarAutenticado<{ chave: string }>('/push/chave-publica')])
      .then(([inscricao, resposta]) => {
        if (!ativo) return
        setChave(resposta.chave)
        setEstado(inscricao ? 'ligado' : 'desligado')
      })
      .catch(() => ativo && setEstado('sem-suporte')) // 404: o servidor está sem push
    return () => {
      ativo = false
    }
  }, [requisitarAutenticado])

  async function alternar() {
    setMexendo(true)
    setErro(null)
    try {
      if (estado === 'ligado') {
        await desligar(requisitarAutenticado)
        setEstado('desligado')
      } else if (chave) {
        setEstado(await ligar(chave, requisitarAutenticado))
      }
    } catch (e) {
      console.error('Avisos no aparelho:', e) // o detalhe técnico fica no console, para quem for investigar
      if (e instanceof DOMException && e.name === 'NotAllowedError') setEstado('bloqueado')
      else setErro(explicar(e))
    } finally {
      setMexendo(false)
    }
  }

  if (estado === 'verificando') return null
  const ligado = estado === 'ligado'

  return (
    <section className="mt-5 flex flex-col gap-3 rounded-xl border border-borda bg-white p-5 sm:flex-row sm:items-center">
      <span className="grid size-10 shrink-0 place-items-center rounded-full bg-azul-claro text-azul">
        <IconeSino />
      </span>
      <div className="min-w-0 flex-1">
        <h2 className="font-sans text-base font-semibold tracking-normal">Notificações neste aparelho</h2>
        <p className="text-sm text-tinta-suave" aria-live="polite">
          {estado === 'ligado'
            ? 'Ativadas: você fica sabendo do dinheiro que chega e das mudanças na conta, mesmo com o site fechado.'
            : estado === 'desligado'
              ? 'Receba aqui as notificações de dinheiro e de segurança, mesmo com o site fechado.'
              : EXPLICACAO[estado]}
        </p>
        {erro && (
          <p role="alert" className="mt-1 text-sm text-erro">
            {erro}
          </p>
        )}
      </div>
      {(estado === 'ligado' || estado === 'desligado') && (
        <Botao variante={ligado ? 'secundario' : 'primario'} onClick={alternar} carregando={mexendo} className="h-10 shrink-0">
          {ligado ? 'Desativar' : 'Ativar notificações'}
        </Botao>
      )}
    </section>
  )
}
