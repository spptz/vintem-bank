// Tipos das respostas da API. Espelham os records em backend/.../dto:
// se um campo mudar lá, o TypeScript aponta aqui tudo o que quebrou.

export type StatusConta = 'ATIVA' | 'BLOQUEADA' | 'ENCERRADA'

export interface Usuario {
  id: number
  nome: string
  email: string
  cpfMascarado: string
  /** Quando a foto de perfil foi salva; null se não há foto. Muda a cada foto nova. */
  fotoAtualizadaEm: string | null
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
  /** Recado de quem enviou; null se não houver. */
  comentario: string | null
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

/** Dados de um titular, como aparecem no comprovante e na busca de destinatário. */
export interface Titular {
  nome: string
  cpfMascarado: string
  instituicao: string
  agencia: string
  conta: string
}

export interface ComprovanteDeposito {
  tipo: 'DEPOSITO'
  transacaoId: number
  valor: number
  /** Número da conta que recebeu. */
  conta: string
  saldoApos?: number
  dataHora: string
}

export interface ComprovanteTransferencia {
  tipo: 'TRANSFERENCIA'
  transacaoId: number
  valor: number
  dataHora: string
  viaPix: boolean
  comentario: string | null
  origem: Titular
  destino: Titular
}

/** GET /transacoes/{id}: o campo `tipo` diz qual dos dois formatos chegou. */
export type Comprovante = ComprovanteDeposito | ComprovanteTransferencia

export interface Endereco {
  /** Somente dígitos. */
  cep: string
  logradouro: string
  numero: string
  complemento: string | null
  bairro: string
  cidade: string
  uf: string
}

/** GET /perfil: os dados cadastrais de quem está logado. */
export interface Perfil {
  nome: string
  cpfMascarado: string
  email: string
  /** DDD e número, somente dígitos; null se não cadastrado. */
  telefone: string | null
  endereco: Endereco | null
  agencia: string
  conta: string
}

/** Resposta de PUT /perfil/foto. */
export interface FotoResponse {
  fotoAtualizadaEm: string
}

export type TipoChavePix = 'CPF' | 'EMAIL' | 'TELEFONE' | 'ALEATORIA'

export interface ChavePix {
  id: number
  tipo: TipoChavePix
  /** Telefone só com dígitos; CPF já mascarado. */
  valor: string
  criadaEm: string
}

/** GET /limites: quanto dá para transferir no período atual. */
export interface Limites {
  limiteDiario: number
  limiteMaximo: number
  /** DIA: das 6h às 20h. NOITE: das 20h às 6h. */
  periodo: 'DIA' | 'NOITE'
  /** O que vale agora; à noite pode ser menor que o limite diário. */
  limiteAgora: number
  usado: number
  disponivel: number
  /** Aumento pedido que ainda não vale. */
  aumento: { valor: number; valeEm: string } | null
}

/** Uma conta salva para transferir mais rápido. */
export interface Contato {
  id: number
  apelido: string | null
  /** Nome do titular da conta. */
  nome: string
  conta: string
}

/** GET /contatos. */
export interface Contatos {
  salvos: Contato[]
  /** Os últimos para quem a pessoa transferiu e que ainda não salvou. */
  recentes: { nome: string; conta: string }[]
}

/** Corpo de erro padrão (RFC 9457) devolvido pelo TratadorDeErros. */
export interface Problema {
  type?: string
  title?: string
  status?: number
  detail?: string
  campos?: { campo: string; mensagem: string }[]
}
