import { somenteDigitos } from './cpf'

/** "4829131" -> "482913-1", aplicado enquanto a pessoa digita. */
export function formatarConta(texto: string): string {
  const d = somenteDigitos(texto).slice(0, 7)
  return d.length > 6 ? `${d.slice(0, 6)}-${d.slice(6)}` : d
}

/**
 * Mesma regra do back-end (GeradorNumeroConta): 6 dígitos + dígito verificador
 * módulo 11, com pesos 2, 3, 4... da direita para a esquerda; 10 ou 11 viram 0.
 */
export function contaValida(texto: string): boolean {
  if (!/^\d{6}-\d$/.test(texto)) return false
  const digitos = texto.slice(0, 6)
  let soma = 0
  for (let i = digitos.length - 1, peso = 2; i >= 0; i--, peso++) soma += Number(digitos[i]) * peso
  const dv = 11 - (soma % 11)
  return (dv >= 10 ? 0 : dv) === Number(texto[7])
}

/** A chave Pix de uma conta que existe só para receber (ContaDeDemonstracao, no back-end). */
export const CHAVE_DE_DEMONSTRACAO = 'demonstracao@vintem.invalid'

/**
 * Chave de idempotência para uma operação de dinheiro. Se o mesmo pedido for
 * reenviado (internet caiu, clique duplo), a API reconhece a chave e devolve
 * o comprovante original em vez de mexer no saldo de novo.
 */
export function novaChaveDeIdempotencia(): string {
  return crypto.randomUUID()
}
