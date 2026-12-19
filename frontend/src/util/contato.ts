import { somenteDigitos } from './cpf'

/** "31999990000" -> "(31) 99999-0000", aplicado enquanto a pessoa digita. Aceita fixo (8 dígitos) e celular (9). */
export function formatarTelefone(texto: string): string {
  const d = somenteDigitos(texto).slice(0, 11)
  if (d.length <= 2) return d
  const ddd = `(${d.slice(0, 2)}) `
  const numero = d.slice(2)
  // O hífen fica sempre antes dos quatro últimos dígitos.
  const corte = numero.length > 8 ? 5 : 4
  return numero.length > corte ? `${ddd}${numero.slice(0, corte)}-${numero.slice(corte)}` : ddd + numero
}

/** Mesma regra do TelefoneRequest: um DDD que existe + celular (começa em 9) ou fixo (começa de 2 a 5). */
export function telefoneValido(texto: string): boolean {
  return /^(1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])(9\d{8}|[2-5]\d{7})$/.test(somenteDigitos(texto))
}

/** "30535901" -> "30535-901", aplicado enquanto a pessoa digita. */
export function formatarCep(texto: string): string {
  const d = somenteDigitos(texto).slice(0, 8)
  return d.length > 5 ? `${d.slice(0, 5)}-${d.slice(5)}` : d
}

export const UFS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA',
  'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
] as const
