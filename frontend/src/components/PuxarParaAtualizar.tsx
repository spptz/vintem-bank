import { useEffect, useRef, useState } from 'react'
import { pedirAtualizacao } from '../util/atualizar'
import { IconeAtualizar } from './Icones'
import { Spinner } from './Spinner'

/** Quanto é preciso puxar (em px, já com a resistência) para valer como "atualizar". */
const LIMIAR = 70
const MAXIMO = 100
/** Fora do app por mais tempo que isto, os dados podem estar velhos: ao voltar, atualiza sozinho. */
const FORA_POR = 30_000

/**
 * "Puxar para atualizar", como nos apps: com a página no topo, puxar para baixo mostra uma bolinha, e soltar
 * depois do limiar busca os dados de novo. O app da tela de início do iPhone não tem isso de fábrica.
 *
 * O CSS (overscroll-behavior: none) tira o "quique" da página, que mostrava o fundo claro por baixo; esta
 * bolinha flutua por cima, sem empurrar nada.
 */
export function PuxarParaAtualizar() {
  const [puxado, setPuxado] = useState(0)
  const [atualizando, setAtualizando] = useState(false)
  // useRef: valores que mudam a cada movimento do dedo, mas que não precisam redesenhar a tela.
  const inicio = useRef<{ x: number; y: number } | null>(null)
  const distancia = useRef(0)

  useEffect(() => {
    function comecar(evento: TouchEvent) {
      // Só no topo da página, e com um dedo.
      inicio.current = window.scrollY <= 0 && evento.touches.length === 1
        ? { x: evento.touches[0].clientX, y: evento.touches[0].clientY }
        : null
      distancia.current = 0
    }

    function mover(evento: TouchEvent) {
      if (!inicio.current) return
      const dx = evento.touches[0].clientX - inicio.current.x
      const dy = evento.touches[0].clientY - inicio.current.y
      if (Math.abs(dx) > Math.abs(dy)) {
        inicio.current = null // gesto para o lado (a faixa de contatos, por exemplo): não é com a gente
        setPuxado(0)
        return
      }
      // Metade do movimento do dedo: dá a sensação de "elástico".
      distancia.current = Math.min(MAXIMO, Math.max(0, dy / 2))
      setPuxado(distancia.current)
    }

    function soltar() {
      if (inicio.current && distancia.current >= LIMIAR) atualizar()
      inicio.current = null
      distancia.current = 0
      setPuxado(0)
    }

    function atualizar() {
      setAtualizando(true)
      pedirAtualizacao()
      setTimeout(() => setAtualizando(false), 700) // tempo de a pessoa ver que algo aconteceu
    }

    // Ao voltar para o app depois de um tempo fora, os números da tela podem estar velhos.
    let saiuEm = 0
    function aoMudarDeAba() {
      if (document.visibilityState === 'hidden') saiuEm = Date.now()
      else if (saiuEm && Date.now() - saiuEm > FORA_POR) pedirAtualizacao()
    }

    window.addEventListener('touchstart', comecar, { passive: true })
    window.addEventListener('touchmove', mover, { passive: true })
    window.addEventListener('touchend', soltar)
    window.addEventListener('touchcancel', soltar)
    document.addEventListener('visibilitychange', aoMudarDeAba)
    return () => {
      window.removeEventListener('touchstart', comecar)
      window.removeEventListener('touchmove', mover)
      window.removeEventListener('touchend', soltar)
      window.removeEventListener('touchcancel', soltar)
      document.removeEventListener('visibilitychange', aoMudarDeAba)
    }
  }, [])

  const visivel = atualizando || puxado > 0
  const pronto = puxado >= LIMIAR
  const deslocamento = atualizando ? LIMIAR : puxado

  return (
    <div
      aria-hidden="true"
      className={`pointer-events-none fixed left-1/2 z-40 grid size-10 -translate-x-1/2 place-items-center rounded-full bg-white text-marinho shadow-md ring-1 ring-borda transition-opacity ${
        visivel ? 'opacity-100' : 'opacity-0'
      }`}
      style={{ top: `calc(env(safe-area-inset-top) + ${deslocamento - 36}px)` }}
    >
      {atualizando ? (
        <Spinner className="size-5" />
      ) : (
        // A seta gira conforme o dedo desce, e fica azul quando soltar já vai atualizar.
        <span className={pronto ? 'text-azul' : ''} style={{ transform: `rotate(${(puxado / LIMIAR) * 270}deg)` }}>
          <IconeAtualizar />
        </span>
      )}
    </div>
  )
}
