import { createContext, useContext } from 'react'

export const FotoContext = createContext<string | null>(null)

/** O endereço da foto de quem está logado, ou null se não houver (ou ainda estiver baixando). */
export function useFoto(): string | null {
  return useContext(FotoContext)
}
