import { Logo } from './Logo'
import { Spinner } from './Spinner'

/** Tela cheia enquanto a sessão é verificada. */
export function TelaDeCarregamento() {
  return (
    <div className="flex min-h-dvh flex-col items-center justify-center gap-6" role="status">
      <Logo />
      <Spinner className="size-6 text-azul" />
      <span className="sr-only">Carregando…</span>
    </div>
  )
}
