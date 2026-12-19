import type { CadastroRequest } from '../api/tipos'
import { digitosVerificadoresDoCpf, formatarCpf } from './cpf'

const NOMES = ['Ana', 'Beatriz', 'Caio', 'Davi', 'Elisa', 'Felipe', 'Helena', 'Igor', 'Júlia', 'Marina', 'Otávio', 'Rafael']
const SOBRENOMES = ['Almeida', 'Barros', 'Cardoso', 'Duarte', 'Esteves', 'Figueira', 'Moraes', 'Peixoto', 'Ramos', 'Teixeira']

/** Um número inteiro de 0 até limite - 1, do gerador seguro do navegador (Math.random é previsível). */
const sortear = (limite: number) => crypto.getRandomValues(new Uint32Array(1))[0] % limite
const escolher = <T>(lista: readonly T[]) => lista[sortear(lista.length)]

const semAcentos = (texto: string) => texto.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()

/** Nove dígitos sorteados mais os dois verificadores: passa na validação, mas não foi tirado de ninguém. */
function cpfFicticio(): string {
  const base = String(sortear(1_000_000_000)).padStart(9, '0')
  return formatarCpf(base + digitosVerificadoresDoCpf(base))
}

/** Sem letras e números que se confundem (l e 1, O e 0), porque a pessoa pode querer anotar. */
function senhaFicticia(): string {
  const letras = Array.from({ length: 6 }, () => escolher([...'abcdefghjkmnpqrstuvwxyz'])).join('')
  const numeros = Array.from({ length: 4 }, () => escolher([...'23456789'])).join('')
  return `${letras}-${numeros}`
}

/** Um cadastro inteiro de mentira, para quem só quer conhecer o site sem digitar os próprios dados. */
export function gerarDadosFicticios(): CadastroRequest {
  const nome = escolher(NOMES)
  const sobrenome = escolher(SOBRENOMES)
  return {
    nome: `${nome} ${sobrenome}`,
    cpf: cpfFicticio(),
    // example.com é reservado para exemplos: nenhum e-mail dele é de alguém.
    email: `${semAcentos(nome)}.${semAcentos(sobrenome)}${1000 + sortear(9000)}@example.com`,
    senha: senhaFicticia(),
  }
}
