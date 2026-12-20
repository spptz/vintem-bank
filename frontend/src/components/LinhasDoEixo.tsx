import { formatarMarca } from '../util/grafico'

/**
 * As linhas horizontais de um gráfico, com os valores à esquerda. São só apoio para a leitura, então
 * ficam fora do leitor de tela. O gráfico em volta precisa de `relative` e `pl-16`.
 */
export function LinhasDoEixo({ marcas, topo, oculto }: { marcas: number[]; topo: number; oculto: boolean }) {
  return marcas.map((marca) => (
    <div key={marca} aria-hidden="true" className="absolute inset-x-0 flex items-center" style={{ bottom: `${(marca / topo) * 100}%` }}>
      <span className="absolute left-0 w-14 -translate-y-px text-right text-xs text-tinta-suave tabular-nums">
        {oculto ? '••••' : formatarMarca(marca, topo)}
      </span>
      <span className={`ml-16 h-px flex-1 ${marca === 0 ? 'bg-tinta-suave/40' : 'bg-borda'}`} />
    </div>
  ))
}
