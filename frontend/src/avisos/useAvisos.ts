import { createContext, useContext } from 'react'

export interface ValorDosAvisos {
  /** Quantos avisos ainda não foram vistos. */
  naoLidas: number
  /** A tela de avisos marcou tudo como lido: o número some na hora, sem esperar a próxima checagem. */
  zerar(): void
}

export const AvisosContext = createContext<ValorDosAvisos>({ naoLidas: 0, zerar: () => {} })

export function useAvisos(): ValorDosAvisos {
  return useContext(AvisosContext)
}
