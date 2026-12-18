import { Link } from 'react-router'
import { Logo } from '../components/Logo'

export function NaoEncontrada() {
  return (
    <div className="flex min-h-dvh flex-col items-center justify-center gap-4 px-6 text-center">
      <Logo />
      <h1 className="mt-6 text-2xl font-semibold">Página não encontrada</h1>
      <p className="text-tinta-suave">O endereço pode ter mudado ou nunca ter existido.</p>
      <Link to="/" className="mt-2 font-semibold text-azul hover:underline">
        Voltar ao início
      </Link>
    </div>
  )
}
