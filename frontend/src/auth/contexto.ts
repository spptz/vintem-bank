import { createContext } from 'react'
import type { OpcoesDeRequisicao } from '../api/cliente'
import type { CadastroRequest, Conta, LoginRequest, Usuario } from '../api/tipos'

/**
 * Em que pé está a sessão. É uma "união discriminada": o campo `fase`
 * diz qual formato o objeto tem, e o TypeScript só deixa ler `usuario`
 * depois de conferir que fase === 'autenticado'.
 */
export type EstadoDaSessao =
  | { fase: 'verificando' }
  | { fase: 'anonimo'; aviso?: string }
  | { fase: 'autenticado'; usuario: Usuario; conta: Conta }

export interface ValorDaAuth {
  estado: EstadoDaSessao
  entrar(dados: LoginRequest): Promise<void>
  cadastrar(dados: CadastroRequest): Promise<void>
  sair(): Promise<void>
  /** Encerra a conta no banco e, se der certo, a sessão neste aparelho. */
  encerrarConta(senha: string): Promise<void>
  /** Reflete na tela (ex.: o nome no menu) uma mudança que a API já gravou. */
  atualizarUsuario(mudancas: Partial<Usuario>): void
  /** Como `requisitar`, mas manda o token e renova a sessão se ele tiver vencido. */
  requisitarAutenticado<T>(caminho: string, opcoes?: OpcoesDeRequisicao): Promise<T>
  /**
   * Manda o token, mas nunca renova a sessão: com o token vencido, só falha. Para pedidos que o site faz
   * sozinho, sem a pessoa pedir; eles não podem contar como "a pessoa está usando".
   */
  requisitarSemRenovar<T>(caminho: string, opcoes?: OpcoesDeRequisicao): Promise<T>
}

export const AuthContext = createContext<ValorDaAuth | null>(null)
