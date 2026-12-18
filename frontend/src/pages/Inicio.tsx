import { useState } from 'react'
import { useAuth } from '../auth/useAuth'
import { Botao } from '../components/Botao'
import { Logo } from '../components/Logo'

/** Página provisória: na parte 6.3 ela ganha saldo, lançamentos e navegação. */
export function Inicio() {
  const { estado, sair } = useAuth()
  const [saindo, setSaindo] = useState(false)

  // <RotaProtegida> garante que só chegamos aqui autenticados;
  // esta checagem é para o TypeScript saber disso também.
  if (estado.fase !== 'autenticado') return null
  const { usuario, conta } = estado
  const primeiroNome = usuario.nome.split(' ')[0]

  async function aoSair() {
    setSaindo(true)
    await sair()
  }

  return (
    <div className="min-h-dvh">
      <header className="bg-marinho">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-5 py-4 sm:px-8">
          <Logo claro />
          <Botao
            variante="fantasma"
            carregando={saindo}
            onClick={aoSair}
            className="h-10 px-4 text-white hover:bg-white/10"
          >
            Sair
          </Botao>
        </div>
        <div className="mx-auto max-w-5xl px-5 pt-6 pb-10 sm:px-8">
          <p className="text-sobre-marinho">Olá,</p>
          <h1 className="text-3xl font-semibold text-white">{primeiroNome}</h1>
        </div>
      </header>

      <main className="mx-auto -mt-6 max-w-5xl px-5 sm:px-8">
        <section className="rounded-xl border border-borda bg-white p-6 shadow-sm">
          <h2 className="text-lg font-semibold">Sua conta</h2>
          <dl className="mt-4 grid grid-cols-2 gap-4 sm:grid-cols-4">
            <Dado rotulo="Agência" valor={conta.agencia} />
            <Dado rotulo="Conta" valor={conta.numero} />
            <Dado rotulo="Status" valor={conta.status === 'ATIVA' ? 'Ativa' : conta.status === 'BLOQUEADA' ? 'Bloqueada' : 'Encerrada'} />
            <Dado rotulo="CPF" valor={usuario.cpfMascarado} />
          </dl>
        </section>
        <p className="mt-6 text-sm text-tinta-suave">
          Saldo e últimos lançamentos chegam na próxima parte.
        </p>
      </main>
    </div>
  )
}

function Dado({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div>
      <dt className="text-sm text-tinta-suave">{rotulo}</dt>
      <dd className="mt-0.5 font-medium tabular-nums">{valor}</dd>
    </div>
  )
}
