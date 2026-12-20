// Avisos no aparelho (Web Push): o que o navegador oferece e como ligar e desligar.

type Requisitar = <T>(caminho: string, opcoes?: { method?: string; corpo?: unknown }) => Promise<T>

export type EstadoDoPush =
  /** O navegador não tem push. */
  | 'sem-suporte'
  /** iPhone ou iPad no Safari: lá, o push só existe no app da tela de início. */
  | 'ios-fora-do-app'
  /** A pessoa negou a permissão; só dá para mudar nas configurações do navegador. */
  | 'bloqueado'
  | 'desligado'
  | 'ligado'

export function estadoInicial(): EstadoDoPush | 'verificando' {
  if ('serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window) {
    return Notification.permission === 'denied' ? 'bloqueado' : 'verificando'
  }
  const ios = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)
  return ios ? 'ios-fora-do-app' : 'sem-suporte'
}

/** A inscrição deste aparelho, se houver. Não registra nada: só olha. */
export async function inscricaoAtual(): Promise<PushSubscription | null> {
  const registro = await navigator.serviceWorker.getRegistration()
  return (await registro?.pushManager.getSubscription()) ?? null
}

/**
 * Pede a permissão e inscreve o aparelho. Precisa ser chamada direto do clique: o navegador (o Safari, em
 * especial) só mostra a pergunta se ela vier de um toque da pessoa. Por isso a chave já vem buscada.
 *
 * @param chave a chave pública VAPID do servidor, em base64url
 */
export async function ligar(chave: string, requisitar: Requisitar): Promise<EstadoDoPush> {
  const permissao = await Notification.requestPermission()
  if (permissao !== 'granted') return permissao === 'denied' ? 'bloqueado' : 'desligado'

  const registro = await navigator.serviceWorker.register('/sw.js')
  await navigator.serviceWorker.ready
  const inscricao =
    (await registro.pushManager.getSubscription()) ??
    (await registro.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: deBase64Url(chave) }))
  await requisitar<void>('/push/inscricoes', { method: 'POST', corpo: inscricao.toJSON() })
  return 'ligado'
}

/** Avisa o servidor primeiro: se o navegador cancelasse antes e o servidor falhasse, ficaria um aparelho fantasma. */
export async function desligar(requisitar: Requisitar): Promise<void> {
  const inscricao = await inscricaoAtual()
  if (!inscricao) return
  await requisitar<void>('/push/inscricoes', { method: 'DELETE', corpo: { endpoint: inscricao.endpoint } })
  await inscricao.unsubscribe()
}

/** Ao sair da conta: melhor esforço, e nunca impede a saída. */
export async function desligarAoSair(requisitar: Requisitar): Promise<void> {
  if (!('serviceWorker' in navigator)) return
  try {
    await desligar(requisitar)
  } catch {
    // Sem rede, por exemplo. A inscrição passa para quem entrar depois, ou o servidor a apaga quando expirar.
  }
}

function deBase64Url(texto: string): Uint8Array<ArrayBuffer> {
  const base64 = texto.replace(/-/g, '+').replace(/_/g, '/')
  const binario = atob(base64 + '='.repeat((4 - (base64.length % 4)) % 4))
  return Uint8Array.from(binario, (c) => c.charCodeAt(0))
}
