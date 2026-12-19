import { useId, useState, type ComponentProps } from 'react'
import { CampoTexto } from './CampoTexto'

/** Aceita as mesmas props do CampoTexto, menos as que este componente controla sozinho. */
type CampoSenhaProps = Omit<ComponentProps<typeof CampoTexto>, 'type' | 'id' | 'acessorio'>

/** Campo de senha com o botão Mostrar/Ocultar. */
export function CampoSenha(props: CampoSenhaProps) {
  const id = useId()
  const [visivel, setVisivel] = useState(false)

  return (
    <CampoTexto
      {...props}
      id={id}
      type={visivel ? 'text' : 'password'}
      acessorio={
        // type="button": sem ele, o clique enviaria o formulário.
        <button
          type="button"
          onClick={() => setVisivel((v) => !v)}
          aria-controls={id}
          className="h-9 rounded-md px-3 text-sm font-semibold text-azul hover:bg-azul-claro"
        >
          {visivel ? 'Ocultar' : 'Mostrar'}
          <span className="sr-only"> {props.rotulo.toLowerCase()}</span>
        </button>
      }
    />
  )
}
