import { useCallback, useEffect, useState } from 'react'
import { ErroDaApi } from '../api/cliente'

interface EstadoDosDados<T> {
  dados?: T
  erro?: string
  carregando: boolean
}

/**
 * Busca dados quando a tela abre e expõe os três estados que toda tela
 * precisa tratar: carregando, erro e pronto.
 *
 * `buscar` precisa ser estável (useCallback); se mudar, a busca roda de novo.
 * Se a tela fechar antes da resposta, o pedido é cancelado (AbortController)
 * e o resultado é ignorado, para não atualizar uma tela que já não existe.
 */
export function useDados<T>(buscar: (sinal: AbortSignal) => Promise<T>) {
  const [estado, setEstado] = useState<EstadoDosDados<T>>({ carregando: true })
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    const controle = new AbortController()
    buscar(controle.signal).then(
      (dados) => {
        if (!controle.signal.aborted) setEstado({ dados, carregando: false })
      },
      (erro: unknown) => {
        if (controle.signal.aborted) return
        const mensagem = erro instanceof ErroDaApi ? erro.message : 'Algo deu errado. Tente de novo.'
        setEstado((atual) => ({ dados: atual.dados, erro: mensagem, carregando: false }))
      },
    )
    // Função de limpeza: o React a chama quando a tela sai ou antes de rodar o efeito de novo.
    return () => controle.abort()
  }, [buscar, tentativa])

  const recarregar = useCallback(() => {
    setEstado((atual) => ({ dados: atual.dados, carregando: true }))
    setTentativa((t) => t + 1)
  }, [])

  return { ...estado, recarregar }
}
