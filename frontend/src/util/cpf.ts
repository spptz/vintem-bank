export const somenteDigitos = (texto: string) => texto.replace(/\D/g, '')

/** "52998224725" -> "529.982.247-25", aplicado enquanto a pessoa digita. */
export function formatarCpf(texto: string): string {
  const d = somenteDigitos(texto).slice(0, 11)
  return d
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d{1,2})$/, '.$1-$2')
}

/** Os dois últimos dígitos de um CPF, calculados a partir dos nove primeiros. */
export function digitosVerificadoresDoCpf(base: string): string {
  const calcular = (digitos: string) => {
    let soma = 0
    for (let i = 0; i < digitos.length; i++) soma += Number(digitos[i]) * (digitos.length + 1 - i)
    const resto = (soma * 10) % 11
    return resto === 10 ? 0 : resto
  }
  const primeiro = calcular(base)
  return `${primeiro}${calcular(base + primeiro)}`
}

/** Mesma regra do back-end (@CPF): 11 dígitos, não repetidos, dígitos verificadores válidos. */
export function cpfValido(texto: string): boolean {
  const d = somenteDigitos(texto)
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false
  return digitosVerificadoresDoCpf(d.slice(0, 9)) === d.slice(9)
}
