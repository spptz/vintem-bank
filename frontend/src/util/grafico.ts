/**
 * As marcas do eixo, em números redondos: um máximo de 1.830 dá 0, 1.000 e 2.000.
 * O passo é sempre 1, 2 ou 5 vezes uma potência de 10, como numa régua.
 */
export function marcasDoEixo(maximo: number): number[] {
  if (maximo <= 0) return [0]
  const ideal = maximo / 3
  const potencia = 10 ** Math.floor(Math.log10(ideal))
  const passo = [1, 2, 5, 10].map((n) => n * potencia).find((p) => p >= ideal) ?? maximo
  return Array.from({ length: Math.ceil(maximo / passo) + 1 }, (_, i) => i * passo)
}

const inteiro = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })
const compacto = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', notation: 'compact' })

/** "R$ 2.000", ou "R$ 20 mil" quando o eixo é grande e o número inteiro não caberia. */
export function formatarMarca(valor: number, topo: number): string {
  return (topo >= 10_000 ? compacto : inteiro).format(valor)
}

const porcento = new Intl.NumberFormat('pt-BR', { style: 'percent', maximumFractionDigits: 0 })

/** "44%". Uma parte pequena vira "< 1%", e não "0%", que pareceria nada. */
export function formatarParte(parte: number, total: number): string {
  const fracao = total > 0 ? parte / total : 0
  return fracao > 0 && fracao < 0.01 ? '< 1%' : porcento.format(fracao)
}
