import type { TipoChavePix } from '../api/tipos'
import { contaValida, formatarConta } from './conta'
import { formatarTelefone, telefoneValido } from './contato'
import { cpfValido, formatarCpf, somenteDigitos } from './cpf'

/** Para quem vai o dinheiro: o número de uma conta ou uma chave Pix de algum tipo. */
export interface Destino {
  tipo: 'CONTA' | TipoChavePix
  valor: string
}

export const NOME_DO_TIPO: Record<Destino['tipo'], string> = {
  CONTA: 'Conta do Vintém Bank',
  CPF: 'CPF',
  EMAIL: 'E-mail',
  TELEFONE: 'Celular ou telefone',
  ALEATORIA: 'Chave aleatória',
}

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const ALEATORIA = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i

/**
 * Descobre o que a pessoa digitou. Devolve uma lista porque pode haver mais de uma resposta:
 * um CPF e um celular têm 11 dígitos, e alguns números servem para os dois.
 *
 * - lista vazia: não é nada que a gente conheça (ou ainda está incompleto)
 * - um item: sabemos o que é
 * - dois itens: a tela precisa perguntar, em vez de adivinhar
 */
export function identificarDestino(texto: string): Destino[] {
  const limpo = texto.trim()
  if (EMAIL.test(limpo)) return [{ tipo: 'EMAIL', valor: limpo.toLowerCase() }]
  if (ALEATORIA.test(limpo)) return [{ tipo: 'ALEATORIA', valor: limpo.toLowerCase() }]
  if (!/^[\d\s().+-]+$/.test(limpo)) return []

  // "+55 31 99999-0000": com o código do país, só pode ser telefone.
  const semPais = limpo.startsWith('+55') ? limpo.slice(3) : limpo
  const digitos = somenteDigitos(semPais)
  if (digitos.length === 7 && contaValida(formatarConta(digitos))) return [{ tipo: 'CONTA', valor: formatarConta(digitos) }]

  const possiveis: Destino[] = []
  if (telefoneValido(digitos)) possiveis.push({ tipo: 'TELEFONE', valor: digitos })
  if (semPais === limpo && cpfValido(digitos)) possiveis.push({ tipo: 'CPF', valor: digitos })
  return possiveis
}

/** A chave do jeito que as pessoas leem. O CPF já chega mascarado da API. */
export function formatarChave(tipo: TipoChavePix, valor: string): string {
  if (tipo === 'TELEFONE') return formatarTelefone(valor)
  if (tipo === 'CPF' && !valor.includes('*')) return formatarCpf(valor)
  return valor
}
