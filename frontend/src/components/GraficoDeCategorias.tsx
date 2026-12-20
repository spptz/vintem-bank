import { useState } from 'react'
import { Link } from 'react-router'
import type { Categoria, TotalPorCategoria } from '../api/tipos'
import { CATEGORIAS } from '../util/categorias'
import { formatarMoeda } from '../util/formato'
import { formatarParte } from '../util/grafico'

/** Espaço entre as fatias, na mesma escala de 0 a 100 da volta inteira. */
const VAO = 0.5

interface GraficoDeCategoriasProps {
  /** Da maior soma para a menor, sem repetição. */
  categorias: TotalPorCategoria[]
  total: number
  oculto: boolean
  /** O extrato do mesmo período, só com a categoria. */
  linkDe: (categoria: Categoria) => string
}

/**
 * Rosca com a lista ao lado, na mesma ordem. A rosca é um apoio visual: tudo o que ela diz está escrito na
 * lista, que é o que o teclado e o leitor de tela usam.
 *
 * Cada fatia é um círculo inteiro em que só um pedaço da borda aparece. `pathLength={100}` diz ao SVG para
 * tratar a volta como 100, e aí `strokeDasharray="30 70"` pinta 30% dela.
 */
export function GraficoDeCategorias({ categorias, total, oculto, linkDe }: GraficoDeCategoriasProps) {
  const [ativa, setAtiva] = useState<Categoria | null>(null)
  const emDestaque = categorias.find((c) => c.categoria === ativa)

  // Cada fatia começa onde a anterior termina.
  const fatias = categorias.map((c, i) => ({
    ...c,
    inicio: categorias.slice(0, i).reduce((soma, anterior) => soma + (anterior.total / total) * 100, 0),
    tamanho: (c.total / total) * 100,
  }))

  return (
    <div className="mt-5 flex flex-col items-center gap-6 sm:flex-row lg:flex-col">
      <div className="relative size-40 shrink-0" aria-hidden="true">
        {/* O SVG começa a desenhar às 3 horas; girar -90° faz a maior fatia começar no topo. */}
        <svg viewBox="0 0 100 100" className="size-full -rotate-90">
          {fatias.map(({ categoria, inicio, tamanho }) => (
            <circle
              key={categoria}
              cx="50"
              cy="50"
              r="42"
              fill="none"
              stroke={CATEGORIAS[categoria].cor}
              strokeWidth="14"
              pathLength={100}
              // Uma fatia minúscula ainda aparece; uma fatia só ocupa a volta toda, sem vão.
              strokeDasharray={fatias.length === 1 ? undefined : `${Math.max(tamanho - VAO, 0.4)} 100`}
              strokeDashoffset={-inicio}
              onPointerEnter={() => setAtiva(categoria)}
              onPointerLeave={() => setAtiva(null)}
              className={`transition-opacity ${ativa && ativa !== categoria ? 'opacity-30' : ''}`}
            />
          ))}
        </svg>
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
          <span className="text-xs text-tinta-suave">{emDestaque ? CATEGORIAS[emDestaque.categoria].nome : 'Saiu'}</span>
          <span className="font-titulo text-sm font-semibold">
            {oculto ? '••••' : formatarMoeda(emDestaque?.total ?? total)}
          </span>
        </div>
      </div>

      <ul className="w-full min-w-0 sm:flex-1">
        {categorias.map((c) => (
          <li key={c.categoria}>
            <Link
              to={linkDe(c.categoria)}
              onPointerEnter={() => setAtiva(c.categoria)}
              onPointerLeave={() => setAtiva(null)}
              onFocus={() => setAtiva(c.categoria)}
              onBlur={() => setAtiva(null)}
              className="-mx-2 flex items-center gap-2.5 rounded-lg px-2 py-2 text-sm transition-colors hover:bg-fundo"
            >
              <span aria-hidden="true" className="size-3 shrink-0 rounded-sm" style={{ backgroundColor: CATEGORIAS[c.categoria].cor }} />
              <span className="min-w-0 flex-1">
                <span className="font-medium">{CATEGORIAS[c.categoria].nome}</span>{' '}
                <span className="text-tinta-suave tabular-nums">{formatarParte(c.total, total)}</span>
              </span>
              <span className="shrink-0 font-semibold tabular-nums">{oculto ? '••••' : formatarMoeda(c.total)}</span>
            </Link>
          </li>
        ))}
      </ul>
    </div>
  )
}
