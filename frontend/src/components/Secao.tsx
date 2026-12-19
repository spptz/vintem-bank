import { useEffect, useId, useRef, type ReactNode } from 'react'
import { IconeSeta } from './Icones'

interface SecaoProps {
  titulo: string
  /** O valor atual, visível com a seção fechada. */
  resumo: string
  aberta: boolean
  aoAlternar: () => void
  /** Confirmação exibida depois de salvar, ex.: "Telefone salvo.". */
  aviso?: string
  children: ReactNode
}

/**
 * Uma linha que se expande para mostrar um formulário.
 *
 * Ela não guarda se está aberta: recebe isso de quem a usa. Assim a tela consegue
 * manter uma seção aberta por vez, o que cada seção, sozinha, não teria como saber.
 */
export function Secao({ titulo, resumo, aberta, aoAlternar, aviso, children }: SecaoProps) {
  const id = useId()
  const botao = useRef<HTMLButtonElement>(null)
  const estavaAberta = useRef(false)

  // Ao salvar, o formulário some junto com o botão que tinha o foco. Sem isto,
  // quem navega pelo teclado voltaria ao começo da página.
  useEffect(() => {
    if (estavaAberta.current && !aberta && document.activeElement === document.body) botao.current?.focus()
    estavaAberta.current = aberta
  }, [aberta])

  return (
    <li>
      <h2>
        <button
          ref={botao}
          type="button"
          onClick={aoAlternar}
          aria-expanded={aberta}
          aria-controls={id}
          className="flex w-full items-center gap-4 px-5 py-4 text-left hover:bg-fundo/70"
        >
          <span className="min-w-0 flex-1">
            <span className="block font-sans font-semibold tracking-normal">{titulo}</span>
            <span className="mt-0.5 block font-sans text-sm tracking-normal break-words text-tinta-suave">{resumo}</span>
          </span>
          <IconeSeta className={`size-5 shrink-0 text-tinta-suave transition-transform ${aberta ? '-rotate-90' : 'rotate-90'}`} />
        </button>
      </h2>
      <p role="status" className={aviso ? 'px-5 pb-4 text-sm font-medium text-verde' : ''}>
        {aviso}
      </p>
      <div id={id} hidden={!aberta}>
        {/* Fechada, a seção nem existe na tela: ao reabrir, o formulário começa do zero. */}
        {aberta && <div className="px-5 pt-1 pb-6">{children}</div>}
      </div>
    </li>
  )
}
