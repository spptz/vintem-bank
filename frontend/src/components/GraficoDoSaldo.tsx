import { useState, type PointerEvent } from 'react'
import type { SaldoNoDia } from '../api/tipos'
import { formatarDiaCurto, formatarMes, formatarMoeda, ultimoDiaDoMes } from '../util/formato'
import { marcasDoEixo } from '../util/grafico'
import { LinhasDoEixo } from './LinhasDoEixo'

interface GraficoDoSaldoProps {
  /** Um ponto por dia do mês, ou um por mês do ano. Pode parar antes do fim: o futuro não aparece. */
  saldos: SaldoNoDia[]
  anual: boolean
  oculto: boolean
}

/**
 * A linha do saldo. A posição e o valor em destaque ficam escritos em cima do gráfico; sem tocar em nada,
 * é o último ponto.
 *
 * Por cima do desenho há um <input type="range"> invisível. É ele que dá de graça o que um gráfico
 * costuma não ter: setas do teclado, arrastar com o dedo e um texto para o leitor de tela.
 */
export function GraficoDoSaldo({ saldos, anual, oculto }: GraficoDoSaldoProps) {
  const [apontado, setApontado] = useState<number | null>(null)
  // O período pode ter mudado para um com menos pontos: nunca aponta para fora da lista.
  const indice = Math.min(apontado ?? saldos.length - 1, saldos.length - 1)
  const destaque = saldos[indice]

  const marcas = marcasDoEixo(Math.max(...saldos.map((s) => s.saldo)))
  const topo = marcas[marcas.length - 1] || 1

  // O eixo tem o mês (ou o ano) inteiro, mesmo que a linha pare hoje.
  const posicoes = anual ? 12 : Number(ultimoDiaDoMes(destaque.dia.slice(0, 7)).slice(8))
  const posicaoDe = ({ dia }: SaldoNoDia) => Number(anual ? dia.slice(5, 7) : dia.slice(8)) - 1
  const x = (s: SaldoNoDia) => (posicaoDe(s) / (posicoes - 1)) * 100
  const y = (s: SaldoNoDia) => 100 - (s.saldo / topo) * 100
  const primeiro = saldos[0]
  const ultimo = saldos[saldos.length - 1]

  const linha = saldos.map((s) => `${x(s)},${y(s)}`).join(' ')
  const rotulo = (s: SaldoNoDia) =>
    anual && s.dia === ultimoDiaDoMes(s.dia.slice(0, 7)) ? `Fim de ${formatarMes(s.dia.slice(0, 7), 'longo')}` : formatarDiaCurto(s.dia).replace('.', '')
  const marcasDoTempo = anual ? [0, 3, 6, 9] : [0, 7, 14, 21, 28].filter((p) => p < posicoes)

  function apontarMaisPerto(evento: PointerEvent<HTMLDivElement>) {
    const area = evento.currentTarget.getBoundingClientRect()
    const alvo = ((evento.clientX - area.left) / area.width) * (posicoes - 1) - posicaoDe(primeiro)
    setApontado(Math.max(0, Math.min(saldos.length - 1, Math.round(alvo))))
  }

  return (
    <div>
      <p className="mt-1 text-sm text-tinta-suave">
        {rotulo(destaque)}: <span className="font-semibold text-tinta tabular-nums">{oculto ? 'R$ ••••' : formatarMoeda(destaque.saldo)}</span>
      </p>

      <div className="relative mt-6 h-48 pl-16">
        <LinhasDoEixo marcas={marcas} topo={topo} oculto={oculto} />

        <div
          className="relative mx-2 h-full touch-pan-y"
          onPointerMove={apontarMaisPerto}
          onPointerLeave={(e) => e.pointerType === 'mouse' && setApontado(null)}
        >
          {/* preserveAspectRatio="none" estica o desenho até a largura do cartão;
              non-scaling-stroke impede que a linha engrosse junto. */}
          <svg aria-hidden="true" viewBox="0 0 100 100" preserveAspectRatio="none" className="absolute inset-0 size-full overflow-visible text-marinho">
            <polygon points={`${x(primeiro)},100 ${linha} ${x(ultimo)},100`} className="fill-current opacity-8" />
            <polyline points={linha} fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" vectorEffect="non-scaling-stroke" />
          </svg>

          <span aria-hidden="true" className="absolute inset-y-0 w-px bg-tinta-suave/40" style={{ left: `${x(destaque)}%` }} />

          {saldos.length > 1 && (
            <input
              type="range"
              min={0}
              max={saldos.length - 1}
              value={indice}
              onChange={(e) => setApontado(Number(e.target.value))}
              aria-label={anual ? 'Mês do gráfico' : 'Dia do gráfico'}
              aria-valuetext={`${rotulo(destaque)}${oculto ? '' : `: ${formatarMoeda(destaque.saldo)}`}`}
              className="peer absolute inset-y-0 h-full cursor-pointer opacity-0"
              style={{ left: `${x(primeiro)}%`, width: `${x(ultimo) - x(primeiro)}%` }}
            />
          )}
          {/* O círculo é HTML, e não SVG: dentro do desenho esticado ele viraria uma elipse. */}
          <span
            aria-hidden="true"
            className="pointer-events-none absolute size-3 -translate-x-1/2 -translate-y-1/2 rounded-full bg-marinho ring-2 ring-white peer-focus-visible:outline-2 peer-focus-visible:outline-offset-4 peer-focus-visible:outline-azul"
            style={{ left: `${x(destaque)}%`, top: `${y(destaque)}%` }}
          />

          <div aria-hidden="true" className="absolute inset-x-0 top-full mt-2 text-xs text-tinta-suave">
            {marcasDoTempo.map((p) => (
              <span key={p} className="absolute -translate-x-1/2" style={{ left: `${(p / (posicoes - 1)) * 100}%` }}>
                {anual ? formatarMes(`2000-${String(p + 1).padStart(2, '0')}`, 'curto') : p + 1}
              </span>
            ))}
          </div>
        </div>
      </div>
      <div className="h-7" />
    </div>
  )
}
