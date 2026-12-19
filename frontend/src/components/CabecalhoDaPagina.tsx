import { Link } from 'react-router'

/** Título de uma tela interna, com o link para a tela anterior. */
export function CabecalhoDaPagina({ titulo, voltarPara }: { titulo: string; voltarPara: string }) {
  return (
    <div className="flex items-center justify-between gap-4">
      <h1 className="text-3xl font-semibold">{titulo}</h1>
      <Link to={voltarPara} className="text-sm font-semibold text-azul hover:underline">
        Voltar
      </Link>
    </div>
  )
}
