import type { Problema } from './tipos'

const BASE = '/api'

/** Erro vindo da API, já com a mensagem em português pronta para a tela. */
export class ErroDaApi extends Error {
  /** Status HTTP; 0 quando nem chegou resposta (servidor fora, sem rede). */
  readonly status: number
  /** Erros por campo, ex.: { cpf: 'CPF inválido.' }. */
  readonly campos: Record<string, string>
  /** Segundos do cabeçalho Retry-After (bloqueio de login). */
  readonly tentarDeNovoEm?: number

  constructor(status: number, mensagem: string, campos: Record<string, string> = {}, tentarDeNovoEm?: number) {
    super(mensagem)
    this.name = 'ErroDaApi'
    this.status = status
    this.campos = campos
    this.tentarDeNovoEm = tentarDeNovoEm
  }
}

export interface OpcoesDeRequisicao extends Omit<RequestInit, 'body'> {
  /** Objeto enviado como JSON. */
  corpo?: unknown
  /** Token de acesso; vira o cabeçalho Authorization. */
  token?: string
}

/**
 * fetch com tipagem: devolve o JSON da resposta como T
 * ou lança ErroDaApi com a mensagem do back-end.
 */
export async function requisitar<T>(caminho: string, opcoes: OpcoesDeRequisicao = {}): Promise<T> {
  const { corpo, token, headers: cabecalhosExtras, ...resto } = opcoes
  const cabecalhos = new Headers(cabecalhosExtras)
  cabecalhos.set('Accept', 'application/json')
  if (corpo !== undefined) cabecalhos.set('Content-Type', 'application/json')
  if (token) cabecalhos.set('Authorization', `Bearer ${token}`)

  let resposta: Response
  try {
    resposta = await fetch(BASE + caminho, {
      ...resto,
      headers: cabecalhos,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
      credentials: 'same-origin',
    })
  } catch (erro) {
    // Pedido cancelado de propósito (a tela fechou): repassa o erro original.
    if (resto.signal?.aborted) throw erro
    throw new ErroDaApi(0, 'Não foi possível falar com o servidor. Confira sua conexão e tente de novo.')
  }

  if (resposta.ok) {
    if (resposta.status === 204) return undefined as T
    return (await resposta.json()) as T
  }
  throw await erroDaResposta(resposta)
}

async function erroDaResposta(resposta: Response): Promise<ErroDaApi> {
  let problema: Problema = {}
  if (resposta.headers.get('Content-Type')?.includes('json')) {
    try {
      problema = (await resposta.json()) as Problema
    } catch {
      // corpo inválido: seguimos com a mensagem genérica abaixo
    }
  }

  const campos: Record<string, string> = {}
  for (const { campo, mensagem } of problema.campos ?? []) {
    campos[campo] ??= mensagem
  }

  const retryAfter = Number(resposta.headers.get('Retry-After'))
  const mensagem = problema.detail ?? mensagemPadrao(resposta.status)
  return new ErroDaApi(resposta.status, mensagem, campos, retryAfter > 0 ? retryAfter : undefined)
}

function mensagemPadrao(status: number): string {
  if (status >= 500) return 'O servidor está indisponível no momento. Tente de novo em instantes.'
  if (status === 401) return 'Sua sessão terminou. Entre de novo para continuar.'
  if (status === 403) return 'Você não tem acesso a esse recurso.'
  return 'Algo deu errado. Tente de novo.'
}
