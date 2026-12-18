// Tipos das respostas da API. Espelham os records em backend/.../dto:
// se um campo mudar lá, o TypeScript aponta aqui tudo o que quebrou.

export type StatusConta = 'ATIVA' | 'BLOQUEADA' | 'ENCERRADA'

export interface Usuario {
  id: number
  nome: string
  email: string
  cpfMascarado: string
}

export interface Conta {
  agencia: string
  numero: string
  /** BigDecimal no back-end; chega como número JSON (ex.: 1500.5). */
  saldo: number
  status: StatusConta
}

/** Resposta de /auth/cadastro, /auth/login e /auth/refresh. */
export interface AuthResponse {
  token: string
  tipo: string
  /** Data ISO-8601 em UTC. */
  expiraEm: string
  usuario: Usuario
  conta: Conta
}

export interface CadastroRequest {
  nome: string
  cpf: string
  email: string
  senha: string
}

export interface LoginRequest {
  identificador: string
  senha: string
}

export type TipoLancamento = 'CREDITO' | 'DEBITO'

/** Um item de GET /extrato. */
export interface ItemDoExtrato {
  lancamentoId: number
  /** Para reabrir o comprovante em GET /transacoes/{id}. */
  transacaoId: number
  /** Data ISO-8601 em UTC. */
  dataHora: string
  tipo: TipoLancamento
  descricao: string
  valor: number
  saldoApos: number
  /** A outra pessoa da transferência; null em depósitos. */
  contraparte: { nome: string; conta: string } | null
}

export interface ExtratoResponse {
  itens: ItemDoExtrato[]
  pagina: number
  tamanho: number
  totalItens: number
  totalPaginas: number
  /** Datas AAAA-MM-DD, no horário de Brasília. */
  periodo: { inicio: string; fim: string }
}

/** Corpo de erro padrão (RFC 9457) devolvido pelo TratadorDeErros. */
export interface Problema {
  type?: string
  title?: string
  status?: number
  detail?: string
  campos?: { campo: string; mensagem: string }[]
}
