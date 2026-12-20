/**
 * Um aviso geral de "busque os dados de novo", sem recarregar a página: o que a pessoa digitou num formulário
 * continua lá. Quem busca dados (useDados, o sininho) escuta este evento.
 */
const EVENTO = 'vintem:atualizar'

export function pedirAtualizacao() {
  window.dispatchEvent(new Event(EVENTO))
}

/** @return a função que para de escutar, para usar na limpeza de um useEffect */
export function aoPedirAtualizacao(acao: () => void): () => void {
  window.addEventListener(EVENTO, acao)
  return () => window.removeEventListener(EVENTO, acao)
}
