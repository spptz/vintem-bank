import type { MesDoResumo } from '../api/tipos'
import { formatarMes, formatarMoeda } from '../util/formato'
import { marcasDoEixo } from '../util/grafico'
import { LinhasDoEixo } from './LinhasDoEixo'

/** As duas séries, sempre nesta ordem e com estas cores. Validadas para contraste e daltonismo. */
const SERIES = [
  { campo: 'entrou', nome: 'Entrou', cor: 'bg-azul' },
  { campo: 'saiu', nome: 'Saiu', cor: 'bg-cobre-escuro' },
] as const

interface GraficoPorMesProps {
  meses: MesDoResumo[]
  /** O mês em destaque; null quando o período é o ano inteiro. */
  escolhido: string | null
  oculto: boolean
  aoEscolher: (mes: string) => void
}

/**
 * Colunas de "entrou" e "saiu" por mês, só com HTML e CSS: a altura de cada barra é uma porcentagem
 * da altura do gráfico. Cada mês é um botão de verdade, então o teclado e o leitor de tela já funcionam.
 */
export function GraficoPorMes({ meses, escolhido, oculto, aoEscolher }: GraficoPorMesProps) {
  const marcas = marcasDoEixo(Math.max(...meses.flatMap((m) => [m.entrou, m.saiu])))
  const topo = marcas[marcas.length - 1] || 1

  return (
    <figure>
      <figcaption className="flex flex-wrap gap-x-5 gap-y-1 text-sm text-tinta-suave">
        {SERIES.map(({ nome, cor }) => (
          <span key={nome} className="flex items-center gap-2">
            <span aria-hidden="true" className={`size-3 rounded-sm ${cor}`} />
            {nome}
          </span>
        ))}
      </figcaption>

      <div className="relative mt-5 h-48 pl-16">
        <LinhasDoEixo marcas={marcas} topo={topo} oculto={oculto} />

        <ul className="relative flex h-full">
          {meses.map((mes, i) => (
            <li key={mes.mes} className="group relative flex-1">
              {/* O botão ocupa a coluna inteira e o nome do mês embaixo: fácil de acertar com o dedo. */}
              <button
                type="button"
                aria-pressed={mes.mes === escolhido}
                onClick={() => aoEscolher(mes.mes)}
                className={`absolute inset-x-0.5 -top-2 -bottom-9 rounded-lg transition-colors ${
                  mes.mes === escolhido ? 'bg-azul/8' : 'hover:bg-tinta/4'
                }`}
              >
                <span className="sr-only">
                  {formatarMes(mes.mes, 'completo')}
                  {!oculto && `: entrou ${formatarMoeda(mes.entrou)}, saiu ${formatarMoeda(mes.saiu)}`}
                </span>
                <span
                  aria-hidden="true"
                  className={`absolute inset-x-0 bottom-2 text-xs ${
                    mes.mes === escolhido ? 'font-semibold text-tinta' : 'text-tinta-suave'
                  }`}
                >
                  {/* Num ano inteiro, no celular só cabe a inicial. */}
                  {meses.length > 6 && <span className="sm:hidden">{formatarMes(mes.mes, 'curto')[0].toUpperCase()}</span>}
                  <span className={meses.length > 6 ? 'hidden sm:inline' : ''}>{formatarMes(mes.mes, 'curto')}</span>
                </span>
              </button>

              {/* pointer-events-none: as barras ficam por cima do botão, mas o clique passa por elas. */}
              <div aria-hidden="true" className="pointer-events-none absolute inset-0 flex items-end justify-center gap-0.5">
                {SERIES.map(({ campo, cor }) => (
                  <span
                    key={campo}
                    className={`w-[34%] max-w-4 rounded-t-sm ${cor}`}
                    // Um valor pequeno perto de um enorme sumiria; 2px mostram que existe alguma coisa.
                    style={{ height: `${(mes[campo] / topo) * 100}%`, minHeight: mes[campo] > 0 ? 2 : 0 }}
                  />
                ))}
              </div>

              {/* Aparece com o mouse ou o teclado (focus-visible). No toque não faz falta: os números de cima já mudam. */}
              {!oculto && (
                <div
                  aria-hidden="true"
                  className={`pointer-events-none absolute bottom-full z-10 mb-3 hidden rounded-lg border border-borda bg-white px-3 py-2 text-sm whitespace-nowrap shadow-md group-has-focus-visible:block group-hover:block ${
                    // Nas pontas, a caixa se alinha à borda para não sair do cartão.
                    i === 0 ? 'left-0' : i === meses.length - 1 ? 'right-0' : 'left-1/2 -translate-x-1/2'
                  }`}
                >
                  <p className="text-xs text-tinta-suave">{formatarMes(mes.mes, 'completo')}</p>
                  {SERIES.map(({ campo, nome, cor }) => (
                    <p key={campo} className="mt-1 flex items-center gap-2">
                      <span className={`h-0.5 w-3 rounded-full ${cor}`} />
                      <span className="font-semibold tabular-nums">{formatarMoeda(mes[campo])}</span>
                      <span className="text-tinta-suave">{nome.toLowerCase()}</span>
                    </p>
                  ))}
                </div>
              )}
            </li>
          ))}
        </ul>
      </div>
      <div className="h-9" />
    </figure>
  )
}
