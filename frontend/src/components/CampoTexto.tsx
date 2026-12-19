import { useId, type ComponentProps, type ReactNode } from 'react'

/** Tudo o que um <input> aceita, inclusive `ref`: no React 19, a ref chega ao componente como uma prop comum. */
interface CampoTextoProps extends ComponentProps<'input'> {
  rotulo: string
  /** Mensagem de erro do campo; quando existe, o campo fica vermelho. */
  erro?: string
  /** Texto de ajuda abaixo do campo. */
  dica?: string
  /** Elemento exibido dentro do campo, à direita (ex.: botão "Mostrar"). */
  acessorio?: ReactNode
}

export function CampoTexto({ rotulo, erro, dica, acessorio, id: idRecebido, className = '', ...resto }: CampoTextoProps) {
  // useId gera um id único, para ligar <label>, campo e mensagens (acessibilidade).
  // Quem usa o componente pode passar o próprio id (ex.: para aria-controls).
  const idGerado = useId()
  const id = idRecebido ?? idGerado
  const idMensagem = `${id}-mensagem`
  const mensagem = erro ?? dica

  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <label htmlFor={id} className="text-sm font-medium text-tinta">
        {rotulo}
      </label>
      <div className="relative">
        <input
          id={id}
          {...resto}
          aria-invalid={erro ? true : undefined}
          aria-describedby={mensagem ? idMensagem : undefined}
          className={`h-12 w-full rounded-lg border bg-white px-3.5 text-base text-tinta transition-colors
            placeholder:text-tinta-suave/60 focus:outline-none focus:ring-3 ${acessorio ? 'pr-24' : ''}
            ${erro ? 'border-erro focus:ring-erro/15' : 'border-borda hover:border-tinta-suave/50 focus:border-azul focus:ring-azul/15'}`}
        />
        {acessorio && <div className="absolute inset-y-0 right-1.5 flex items-center">{acessorio}</div>}
      </div>
      {mensagem && (
        <p id={idMensagem} className={`text-sm ${erro ? 'text-erro' : 'text-tinta-suave'}`}>
          {mensagem}
        </p>
      )}
    </div>
  )
}
