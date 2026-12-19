import type { ButtonHTMLAttributes } from 'react'
import { Spinner } from './Spinner'

type Variante = 'primario' | 'secundario' | 'fantasma' | 'perigo'

/**
 * Props tipadas: tudo o que um <button> aceita (onClick, type, disabled...)
 * mais as nossas, `variante` e `carregando`.
 */
interface BotaoProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variante?: Variante
  carregando?: boolean
}

const estilos: Record<Variante, string> = {
  primario: 'bg-azul text-white hover:bg-azul-forte',
  secundario: 'border border-borda bg-white text-tinta hover:bg-fundo',
  fantasma: 'text-azul hover:bg-azul-claro',
  perigo: 'bg-erro text-white hover:bg-erro/90',
}

export function Botao({ variante = 'primario', carregando = false, disabled, className = '', children, ...resto }: BotaoProps) {
  return (
    <button
      {...resto}
      disabled={disabled || carregando}
      aria-busy={carregando || undefined}
      className={`inline-flex h-12 items-center justify-center gap-2 rounded-lg px-5 font-semibold transition-colors
        disabled:cursor-not-allowed disabled:opacity-60 ${estilos[variante]} ${className}`}
    >
      {carregando && <Spinner />}
      {children}
    </button>
  )
}
