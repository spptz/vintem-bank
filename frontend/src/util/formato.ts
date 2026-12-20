// Formatação para o português do Brasil com a API Intl do próprio navegador.

const FUSO = 'America/Sao_Paulo'

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

/** 1500.5 -> "R$ 1.500,50" */
export function formatarMoeda(valor: number): string {
  return moeda.format(valor)
}

/** Valor com sinal, como no extrato: "+ R$ 500,00" ou "− R$ 150,00" (sinal de menos de verdade, U+2212). */
export function formatarMovimento(valor: number, entrada: boolean): string {
  return `${entrada ? '+' : '\u2212'} ${moeda.format(Math.abs(valor))}`
}

// "en-CA" formata como AAAA-MM-DD, prático para comparar e mandar para a API.
const diaIso = new Intl.DateTimeFormat('en-CA', { timeZone: FUSO, year: 'numeric', month: '2-digit', day: '2-digit' })
const hora = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, hour: '2-digit', minute: '2-digit' })
const diaCurto = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, day: 'numeric', month: 'short' })

/** Dia (AAAA-MM-DD) de um instante, no horário de Brasília. */
export function diaEmBrasilia(data: Date = new Date()): string {
  return diaIso.format(data)
}

/** "Hoje, 14:32", "Ontem, 09:10" ou "12 de dez., 14:32". */
export function formatarDataHora(iso: string, agora: Date = new Date()): string {
  const data = new Date(iso)
  const dia = diaEmBrasilia(data)
  const ontem = new Date(agora.getTime() - 24 * 60 * 60 * 1000)

  let rotulo: string
  if (dia === diaEmBrasilia(agora)) rotulo = 'Hoje'
  else if (dia === diaEmBrasilia(ontem)) rotulo = 'Ontem'
  else rotulo = diaCurto.format(data)
  return `${rotulo}, ${hora.format(data)}`
}

/** "14:32", no horário de Brasília. */
export function formatarHora(iso: string): string {
  return hora.format(new Date(iso))
}

const completa = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, dateStyle: 'long', timeStyle: 'short' })

/** "18 de dezembro de 2026 às 14:32", para comprovantes. */
export function formatarDataHoraCompleta(iso: string): string {
  return completa.format(new Date(iso))
}

// --- Datas sem hora (AAAA-MM-DD), como o filtro do extrato usa ---

const doDia = (dia: string) => {
  const [a, m, d] = dia.split('-').map(Number)
  return new Date(Date.UTC(a, m - 1, d))
}
const diaLongo = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: 'numeric', month: 'long' })
const diaLongoComAno = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: 'numeric', month: 'long', year: 'numeric' })
const diaAbreviado = new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', day: 'numeric', month: 'short' })

/** "2026-12-18" + 3 -> "2026-12-21" (aceita negativos). */
export function somarDias(dia: string, dias: number): string {
  const data = doDia(dia)
  data.setUTCDate(data.getUTCDate() + dias)
  return data.toISOString().slice(0, 10)
}

/** Título de um grupo do extrato: "Hoje", "Ontem", "12 de dezembro" ou "12 de dezembro de 2025". */
export function formatarDia(dia: string, hoje: string = diaEmBrasilia()): string {
  if (dia === hoje) return 'Hoje'
  if (dia === somarDias(hoje, -1)) return 'Ontem'
  return (dia.slice(0, 4) === hoje.slice(0, 4) ? diaLongo : diaLongoComAno).format(doDia(dia))
}

/** "18 de nov." — curto, para resumir um período. */
export function formatarDiaCurto(dia: string): string {
  return diaAbreviado.format(doDia(dia))
}

const mesPorEstilo = {
  curto: new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', month: 'short' }),
  longo: new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', month: 'long' }),
  completo: new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC', month: 'long', year: 'numeric' }),
}

/** "2026-12" vira "dez", "dezembro" ou "Dezembro de 2026". */
export function formatarMes(mes: string, estilo: keyof typeof mesPorEstilo): string {
  const texto = mesPorEstilo[estilo].format(doDia(`${mes}-01`)).replace('.', '')
  return estilo === 'completo' ? texto[0].toUpperCase() + texto.slice(1) : texto
}

/** "2026-02" -> "2026-02-28". O dia 0 de um mês é o último do mês anterior. */
export function ultimoDiaDoMes(mes: string): string {
  const [ano, m] = mes.split('-').map(Number)
  return new Date(Date.UTC(ano, m, 0)).toISOString().slice(0, 10)
}

const horaDoDia = new Intl.DateTimeFormat('pt-BR', { timeZone: FUSO, hour: 'numeric', hourCycle: 'h23' })

/**
 * "Bom dia" (5h–11h), "Boa tarde" (12h–17h) ou "Boa noite", pela hora de Brasília.
 * Recebe `agora` em vez de chamar new Date() por dentro: assim um teste
 * escolhe a hora e o resultado é sempre o mesmo (como o Clock no back-end).
 */
export function saudacao(agora: Date = new Date()): string {
  const hora = Number(horaDoDia.format(agora))
  if (hora >= 5 && hora < 12) return 'Bom dia'
  if (hora >= 12 && hora < 18) return 'Boa tarde'
  return 'Boa noite'
}

/** Mesma data um ano antes (29/02 vira 01/03), para pedir o maior período que a API aceita. */
export function umAnoAntes(dia: string): string {
  const [ano, mes, d] = dia.split('-')
  if (mes === '02' && d === '29') return `${Number(ano) - 1}-03-01`
  return `${Number(ano) - 1}-${mes}-${d}`
}
