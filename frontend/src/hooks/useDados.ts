import { useCallback, useEffect, useState } from 'react'
import { ErroDaApi } from '../api/cliente'
import { aoPedirAtualizacao } from '../util/atualizar'

interface Resultado<T> {
  dados?: T
  erro?: string
  /** Status HTTP do erro (0 = sem resposta), para a tela decidir o que oferecer. */
  statusDoErro?: number
  /** Qual busca (e qual tentativa) produziu este resultado. */
  busca?: (sinal: AbortSignal) => Promise<T>
  tentativa?: number
}

/**
 * Busca dados quando a tela abre (e de novo sempre que `buscar` mudar) e
 * expõe os três estados que toda tela precisa tratar: carregando, erro e pronto.
 *
 * - `buscar` precisa ser estável (useCallback): ele muda só quando os
 *   parâmetros mudam (ex.: a página do extrato), e aí a busca roda de novo.
 * - `carregando` é calculado, não guardado: o resultado guardado é de outra
 *   busca (ou tentativa) do que a atual? Então ainda estamos carregando.
 * - Enquanto carrega, os dados anteriores continuam disponíveis, para a tela
 *   não "piscar" ao trocar de página.
 * - Se a tela fechar antes da resposta, o pedido é cancelado (AbortController).
 */
export function useDados<T>(buscar: (sinal: AbortSignal) => Promise<T>) {
  const [resultado, setResultado] = useState<Resultado<T>>({})
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    const controle = new AbortController()
    buscar(controle.signal).then(
      (dados) => {
        if (!controle.signal.aborted) setResultado({ dados, busca: buscar, tentativa })
      },
      (erro: unknown) => {
        if (controle.signal.aborted) return
        const mensagem = erro instanceof ErroDaApi ? erro.message : 'Algo deu errado. Tente de novo.'
        const statusDoErro = erro instanceof ErroDaApi ? erro.status : undefined
        setResultado((atual) => ({ dados: atual.dados, erro: mensagem, statusDoErro, busca: buscar, tentativa }))
      },
    )
    // Função de limpeza: o React a chama quando a tela sai ou antes de rodar o efeito de novo.
    return () => controle.abort()
  }, [buscar, tentativa])

  const recarregar = useCallback(() => setTentativa((t) => t + 1), [])

  // Puxar para atualizar (ou voltar ao app depois de um tempo): toda tela aberta busca os dados de novo.
  useEffect(() => aoPedirAtualizacao(recarregar), [recarregar])

  const carregando = resultado.busca !== buscar || resultado.tentativa !== tentativa
  return {
    dados: resultado.dados,
    erro: carregando ? undefined : resultado.erro,
    statusDoErro: carregando ? undefined : resultado.statusDoErro,
    carregando,
    recarregar,
  }
}
