import type { Categoria } from '../api/tipos'

/**
 * Nome e cor de cada categoria. A cor é da categoria, e não da posição no gráfico: Lazer é sempre roxo,
 * seja o maior gasto ou o menor. As sete cores se distinguem em qualquer combinação, inclusive para
 * quem tem daltonismo; "Outros" é cinza porque não é uma categoria de verdade.
 */
export const CATEGORIAS: Record<Categoria, { nome: string; cor: string }> = {
  ALIMENTACAO: { nome: 'Alimentação', cor: '#cd9728' },
  MORADIA: { nome: 'Moradia', cor: '#0b5acf' },
  TRANSPORTE: { nome: 'Transporte', cor: '#3eb3c6' },
  LAZER: { nome: 'Lazer', cor: '#ac76fd' },
  SAUDE: { nome: 'Saúde', cor: '#e1436b' },
  EDUCACAO: { nome: 'Educação', cor: '#81237c' },
  COMPRAS: { nome: 'Compras', cor: '#1f630a' },
  OUTROS: { nome: 'Outros', cor: '#94a0b2' },
}

export const LISTA_DE_CATEGORIAS = Object.keys(CATEGORIAS) as Categoria[]

/** Confere um texto que veio de fora (a URL, um <select>) antes de tratá-lo como categoria. */
export function lerCategoria(texto: string | null): Categoria | undefined {
  return LISTA_DE_CATEGORIAS.find((c) => c === texto)
}
