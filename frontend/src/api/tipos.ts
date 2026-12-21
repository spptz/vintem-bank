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
  /** Pode usar o painel de administração. */
  admin: boolean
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

/** Com o que foi o dinheiro enviado. Quem escolhe é quem envia, e só ele vê. */
export type Categoria =
  | 'ALIMENTACAO'
  | 'MORADIA'
  | 'TRANSPORTE'
  | 'LAZER'
  | 'SAUDE'
  | 'EDUCACAO'
  | 'COMPRAS'
  | 'OUTROS'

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
  /** null no que entrou. */
  categoria: Categoria | null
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
  /** ESTORNO: a devolução de uma transferência, no sentido contrário. */
  tipo: 'TRANSFERENCIA' | 'ESTORNO'
  transacaoId: number
  valor: number
  dataHora: string
  viaPix: boolean
  comentario: string | null
  /** null para quem recebeu. */
  categoria: Categoria | null
  origem: Titular
  destino: Titular
  /** No estorno, a transferência que ele devolveu. */
  estornoDe: number | null
  /** Se esta transferência foi estornada, o estorno. */
  estorno: { transacaoId: number; dataHora: string } | null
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

export interface MesDoResumo {
  /** AAAA-MM, no horário de Brasília. */
  mes: string
  entrou: number
  saiu: number
}

export interface TotalPorCategoria {
  categoria: Categoria
  total: number
  quantidade: number
}

export interface SaldoNoDia {
  /** AAAA-MM-DD. */
  dia: string
  saldo: number
}

/** GET /resumo?mes=AAAA-MM ou ?ano=AAAA: tudo do mesmo período e calculado no mesmo instante. */
export interface Resumo {
  inicio: string
  fim: string
  /** O mês do primeiro movimento da conta. */
  primeiroMes: string
  entrou: number
  saiu: number
  /** O mês ou o ano anterior; null se a conta ainda não tinha movimento. */
  anterior: { entrou: number; saiu: number } | null
  meses: MesDoResumo[]
  /** Da maior soma para a menor. */
  categorias: TotalPorCategoria[]
  destinos: {
    maiores: { nome: string; conta: string; total: number; quantidade: number }[]
    /** As demais pessoas somadas; null se não houver. */
    outros: { pessoas: number; total: number; quantidade: number } | null
  }
  saldos: SaldoNoDia[]
}

export type TipoNotificacao =
  | 'DINHEIRO_RECEBIDO'
  | 'NOVO_LOGIN'
  | 'SENHA_ALTERADA'
  | 'EMAIL_ALTERADO'
  | 'AUMENTO_DE_LIMITE_PEDIDO'
  | 'LIMITE_AUMENTADO'
  | 'CHAVE_PIX_CADASTRADA'
  | 'CHAVE_PIX_EXCLUIDA'
  | 'ESTORNO_RECEBIDO'
  | 'ESTORNO_DEBITADO'
  | 'CONTA_BLOQUEADA'
  | 'CONTA_DESBLOQUEADA'

/** Um aviso do sininho, já com o texto pronto. */
export interface Notificacao {
  id: number
  tipo: TipoNotificacao
  titulo: string
  mensagem: string
  /** Separado do texto, para a tela poder ocultá-lo. */
  valor: number | null
  dataHora: string
  lida: boolean
  /** Pede o atalho "Não foi você?". */
  seguranca: boolean
  transacaoId: number | null
}

/** GET /notificacoes?pagina=N */
export interface Notificacoes {
  itens: Notificacao[]
  pagina: number
  totalPaginas: number
  naoLidas: number
}

// ---------- administração ----------

export interface AdminConta {
  agencia: string
  numero: string
  nome: string
  email: string
  cpfMascarado: string
  status: StatusConta
  saldo: number
  clienteDesde: string
  admin: boolean
}

export type TipoAcaoAdmin = 'VER_EXTRATO' | 'VER_COMPROVANTE' | 'BLOQUEAR' | 'DESBLOQUEAR' | 'ESTORNAR'

/** Uma linha do registro do que os administradores fizeram. */
export interface AcaoAdmin {
  id: number
  tipo: TipoAcaoAdmin
  admin: string
  conta: string
  titular: string
  transacaoId: number | null
  motivo: string | null
  dataHora: string
}

/** GET /admin/contas */
export interface AdminContas {
  itens: AdminConta[]
  pagina: number
  totalPaginas: number
  total: number
}

/** GET /admin/contas/{numero} */
export interface AdminContaDetalhe {
  conta: AdminConta
  /** Os últimos bloqueios, desbloqueios e estornos, com o motivo. */
  historico: AcaoAdmin[]
}

/** GET /admin/acoes */
export interface AcoesAdmin {
  itens: AcaoAdmin[]
  pagina: number
  totalPaginas: number
}

/** Corpo de erro padrão (RFC 9457) devolvido pelo TratadorDeErros. */
export interface Problema {
  type?: string
  title?: string
  status?: number
  detail?: string
  campos?: { campo: string; mensagem: string }[]
}
