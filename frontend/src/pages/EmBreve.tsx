import { Link } from 'react-router'

/** Página provisória para as telas da etapa 7 (extrato e transferência). */
export function EmBreve({ titulo }: { titulo: string }) {
  return (
    <div className="px-5 pt-10 sm:px-8 lg:px-0 lg:pt-2">
      <h1 className="text-3xl font-semibold">{titulo}</h1>
      <div className="mt-6 rounded-xl border border-dashed border-borda bg-white p-8 text-center">
        <p className="font-medium">Esta tela chega na próxima etapa.</p>
        <Link to="/" className="mt-3 inline-block font-semibold text-azul hover:underline">
          Voltar ao início
        </Link>
      </div>
    </div>
  )
}
