import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useAuth } from '../auth/useAuth'
import { aoPedirAtualizacao } from '../util/atualizar'
import { AvisosContext } from './useAvisos'

/** De quanto em quanto tempo o site pergunta se chegou algo novo. */
const INTERVALO = 30_000

/**
 * Pergunta à API, de tempos em tempos, quantos avisos não lidos existem.
 *
 * - Só com a aba à vista: uma aba esquecida em segundo plano não fica chamando o servidor. Ao voltar
 *   para ela, a checagem é imediata.
 * - Usa `requisitarSemRenovar`. Se cada checagem renovasse a sessão, uma aba aberta nunca deixaria a
 *   sessão expirar, e quem saísse de perto do computador continuaria logado para sempre.
 */
export function AvisosProvider({ children }: { children: ReactNode }) {
  const { requisitarSemRenovar } = useAuth()
  const [naoLidas, setNaoLidas] = useState(0)

  useEffect(() => {
    let controle: AbortController | undefined

    function checar() {
      if (document.visibilityState !== 'visible') return
      controle?.abort() // uma checagem lenta não atropela a seguinte
      controle = new AbortController()
      requisitarSemRenovar<{ quantidade: number }>('/notificacoes/nao-lidas', { signal: controle.signal })
        .then(({ quantidade }) => setNaoLidas(quantidade))
        .catch(() => {
          // Sem rede ou com o token vencido, o número fica como estava; a próxima checagem tenta de novo.
        })
    }

    checar()
    const intervalo = setInterval(checar, INTERVALO)
    document.addEventListener('visibilitychange', checar)
    // Chegou um push (o service worker avisa): confere na hora.
    navigator.serviceWorker?.addEventListener('message', checar)
    const pararDeOuvir = aoPedirAtualizacao(checar)
    // Limpeza: ao sair do site logado, o React para o relógio e remove o ouvinte.
    return () => {
      clearInterval(intervalo)
      document.removeEventListener('visibilitychange', checar)
      navigator.serviceWorker?.removeEventListener('message', checar)
      pararDeOuvir()
      controle?.abort()
    }
  }, [requisitarSemRenovar])

  const zerar = useCallback(() => setNaoLidas(0), [])
  const valor = useMemo(() => ({ naoLidas, zerar }), [naoLidas, zerar])

  return <AvisosContext value={valor}>{children}</AvisosContext>
}
