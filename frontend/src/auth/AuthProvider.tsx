import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { ErroDaApi, requisitar, type OpcoesDeRequisicao } from '../api/cliente'
import type { AuthResponse, CadastroRequest, LoginRequest, Usuario } from '../api/tipos'
import { desligarAoSair } from '../util/push'
import { AuthContext, type EstadoDaSessao, type ValorDaAuth } from './contexto'

const AVISO_SESSAO_ENCERRADA = 'Sua sessão terminou. Entre de novo para continuar.'

const esperar = (ms: number) => new Promise((resolver) => setTimeout(resolver, ms))

/**
 * Guarda a sessão do usuário e a entrega para a árvore inteira via Context.
 *
 * - O token de acesso fica só na memória (useRef), nunca no localStorage:
 *   um script injetado na página não tem onde ir buscá-lo depois.
 * - O refresh token mora num cookie HttpOnly que o JavaScript nem enxerga;
 *   o navegador o manda sozinho para /api/auth/*.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [estado, setEstado] = useState<EstadoDaSessao>({ fase: 'verificando' })
  const token = useRef<string | null>(null)
  const renovacaoEmAndamento = useRef<Promise<AuthResponse> | null>(null)

  const aplicar = useCallback((resposta: AuthResponse) => {
    token.current = resposta.token
    setEstado({ fase: 'autenticado', usuario: resposta.usuario, conta: resposta.conta })
  }, [])

  const encerrarLocalmente = useCallback((aviso?: string) => {
    token.current = null
    setEstado({ fase: 'anonimo', aviso })
  }, [])

  /**
   * Troca o cookie de refresh por um token novo. Chamadas simultâneas
   * reaproveitam a mesma requisição. Se outra aba renovou no mesmo instante,
   * a API responde 409: esperamos um pouco e tentamos com o cookie novo.
   */
  const renovar = useCallback((): Promise<AuthResponse> => {
    renovacaoEmAndamento.current ??= (async () => {
      for (let tentativa = 1; ; tentativa++) {
        try {
          return await requisitar<AuthResponse>('/auth/refresh', { method: 'POST' })
        } catch (erro) {
          const concorrente = erro instanceof ErroDaApi && erro.status === 409
          if (!concorrente || tentativa === 3) throw erro
          await esperar(300 * tentativa)
        }
      }
    })().finally(() => {
      renovacaoEmAndamento.current = null
    })
    return renovacaoEmAndamento.current
  }, [])

  // Ao abrir (ou recarregar) a página, tenta retomar a sessão pelo cookie.
  useEffect(() => {
    renovar()
      .then(aplicar)
      .catch(() => encerrarLocalmente())
  }, [renovar, aplicar, encerrarLocalmente])

  const entrar = useCallback(
    async (dados: LoginRequest) => {
      aplicar(await requisitar<AuthResponse>('/auth/login', { method: 'POST', corpo: dados }))
    },
    [aplicar],
  )

  const cadastrar = useCallback(
    async (dados: CadastroRequest) => {
      aplicar(await requisitar<AuthResponse>('/auth/cadastro', { method: 'POST', corpo: dados }))
    },
    [aplicar],
  )

  const requisitarAutenticado = useCallback(
    async <T,>(caminho: string, opcoes: OpcoesDeRequisicao = {}): Promise<T> => {
      try {
        return await requisitar<T>(caminho, { ...opcoes, token: token.current ?? undefined })
      } catch (erro) {
        if (!(erro instanceof ErroDaApi) || erro.status !== 401) throw erro
      }

      // O token de 10 minutos venceu: renova uma vez e repete o pedido.
      // (Pedidos com Idempotency-Key repetem a mesma chave, então não duplicam.)
      try {
        aplicar(await renovar())
      } catch (erro) {
        encerrarLocalmente(AVISO_SESSAO_ENCERRADA)
        throw erro
      }
      return requisitar<T>(caminho, { ...opcoes, token: token.current ?? undefined })
    },
    [aplicar, renovar, encerrarLocalmente],
  )

  const sair = useCallback(async () => {
    // Antes de sair: este aparelho para de receber os avisos desta conta.
    await desligarAoSair(requisitarAutenticado)
    try {
      await requisitar<void>('/auth/logout', { method: 'POST' })
    } catch {
      // Mesmo sem resposta do servidor, a sessão local acaba aqui.
    }
    encerrarLocalmente()
  }, [encerrarLocalmente, requisitarAutenticado])

  const requisitarSemRenovar = useCallback(
    <T,>(caminho: string, opcoes: OpcoesDeRequisicao = {}): Promise<T> =>
      requisitar<T>(caminho, { ...opcoes, token: token.current ?? undefined }),
    [],
  )

  const encerrarConta = useCallback(
    async (senha: string) => {
      await requisitarAutenticado<void>('/auth/encerrar-conta', { method: 'POST', corpo: { senha } })
      // O servidor já apagou as inscrições; aqui o navegador também esquece a dele.
      await desligarAoSair(async <T,>() => undefined as T)
      encerrarLocalmente('Sua conta foi encerrada. Obrigado por usar o Vintém Bank.')
    },
    [requisitarAutenticado, encerrarLocalmente],
  )

  const atualizarUsuario = useCallback((mudancas: Partial<Usuario>) => {
    setEstado((atual) =>
      atual.fase === 'autenticado' ? { ...atual, usuario: { ...atual.usuario, ...mudancas } } : atual,
    )
  }, [])

  // useMemo evita criar um objeto novo a cada render, o que faria
  // todos os componentes que usam useAuth() renderizarem de novo à toa.
  const valor = useMemo<ValorDaAuth>(
    () => ({ estado, entrar, cadastrar, sair, encerrarConta, atualizarUsuario, requisitarAutenticado, requisitarSemRenovar }),
    [estado, entrar, cadastrar, sair, encerrarConta, atualizarUsuario, requisitarAutenticado, requisitarSemRenovar],
  )

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}
