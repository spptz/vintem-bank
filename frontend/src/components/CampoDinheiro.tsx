import type { Ref } from 'react'
import { formatarMoeda } from '../util/formato'
import { CampoTexto } from './CampoTexto'

interface CampoDinheiroProps {
  rotulo: string
  /** Valor em centavos (inteiro): 15050 = R$ 150,50. Evita erros de arredondamento. */
  centavos: number
  aoMudar: (centavos: number) => void
  erro?: string
  dica?: string
  autoFocus?: boolean
  /** Para quem usa o campo poder levar o cursor até ele. */
  ref?: Ref<HTMLInputElement>
}

/**
 * Campo de dinheiro que se preenche da direita para a esquerda, como num caixa
 * eletrônico: digitar 1, 5, 0, 5, 0 mostra R$ 150,50.
 */
export function CampoDinheiro({ rotulo, centavos, aoMudar, erro, dica, autoFocus, ref }: CampoDinheiroProps) {
  return (
    <CampoTexto
      ref={ref}
      rotulo={rotulo}
      inputMode="numeric"
      autoComplete="off"
      autoFocus={autoFocus}
      value={formatarMoeda(centavos / 100)}
      // Fica só com os dígitos; o limite evita números grandes demais para o JavaScript.
      onChange={(e) => aoMudar(Number(e.target.value.replace(/\D/g, '').slice(0, 11)))}
      erro={erro}
      dica={dica}
      className="[&_input]:font-titulo [&_input]:text-2xl [&_input]:font-semibold"
    />
  )
}
