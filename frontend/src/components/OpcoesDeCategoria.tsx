import { CATEGORIAS, LISTA_DE_CATEGORIAS } from '../util/categorias'

/** As <option> de um campo de categoria. */
export function OpcoesDeCategoria() {
  return LISTA_DE_CATEGORIAS.map((c) => (
    <option key={c} value={c}>
      {CATEGORIAS[c].nome}
    </option>
  ))
}
