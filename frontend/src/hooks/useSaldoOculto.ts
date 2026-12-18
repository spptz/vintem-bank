import { useEffect, useState } from 'react'

const CHAVE = 'vintem:saldo-oculto'

function lerPreferencia(): boolean {
  try {
    return localStorage.getItem(CHAVE) === 'sim'
  } catch {
    return false // navegador sem acesso ao localStorage (ex.: alguns modos privados)
  }
}

/**
 * Lembra se a pessoa escondeu o saldo. É só uma preferência visual, não um
 * dado sensível, então pode ficar no localStorage (o token, não!).
 */
export function useSaldoOculto() {
  // Passar uma função ao useState faz a leitura acontecer só na primeira renderização.
  const [oculto, setOculto] = useState(lerPreferencia)

  useEffect(() => {
    try {
      localStorage.setItem(CHAVE, oculto ? 'sim' : 'nao')
    } catch {
      // sem localStorage, a preferência vale só até recarregar a página
    }
  }, [oculto])

  return [oculto, setOculto] as const
}
