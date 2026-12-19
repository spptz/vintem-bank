import { useId, type ReactNode, type SelectHTMLAttributes } from 'react'

interface CampoSelecaoProps extends SelectHTMLAttributes<HTMLSelectElement> {
  rotulo: string
  erro?: string
  /** Os <option> da lista. */
  children: ReactNode
}

/** Um <select> com o mesmo visual do CampoTexto. */
export function CampoSelecao({ rotulo, erro, children, className = '', ...resto }: CampoSelecaoProps) {
  const id = useId()
  const idMensagem = `${id}-mensagem`

  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <label htmlFor={id} className="text-sm font-medium text-tinta">
        {rotulo}
      </label>
      <select
        id={id}
        {...resto}
        aria-invalid={erro ? true : undefined}
        aria-describedby={erro ? idMensagem : undefined}
        className={`h-12 w-full rounded-lg border bg-white px-3 text-base text-tinta transition-colors focus:outline-none focus:ring-3
          ${erro ? 'border-erro focus:ring-erro/15' : 'border-borda hover:border-tinta-suave/50 focus:border-azul focus:ring-azul/15'}`}
      >
        {children}
      </select>
      {erro && (
        <p id={idMensagem} className="text-sm text-erro">
          {erro}
        </p>
      )}
    </div>
  )
}
