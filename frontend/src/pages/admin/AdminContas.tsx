import { useCallback, useState, type SubmitEvent } from 'react'
import { Link, useSearchParams } from 'react-router'
import type { AdminContas as Resultado } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CampoTexto } from '../../components/CampoTexto'
import { useDados } from '../../hooks/useDados'
import { formatarMoeda } from '../../util/formato'
import { Paginas, Situacao } from './comum'

/** /admin — procurar contas. A busca mora na URL, como os filtros do extrato. */
export function AdminContas() {
  const { requisitarAutenticado } = useAuth()
  const [params, setParams] = useSearchParams()
  const busca = params.get('busca') ?? ''
  const pagina = Math.max(1, Number(params.get('pagina')) || 1)
  const [texto, setTexto] = useState(busca)

  const buscar = useCallback(
    (sinal: AbortSignal) =>
      requisitarAutenticado<Resultado>(`/admin/contas?busca=${encodeURIComponent(busca)}&pagina=${pagina}`, { signal: sinal }),
    [requisitarAutenticado, busca, pagina],
  )
  const { dados, erro, carregando } = useDados(buscar)

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    setParams(texto.trim() ? { busca: texto.trim() } : {})
  }

  return (
    <div className="px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <div className="flex flex-wrap items-baseline justify-between gap-3">
        <h1 className="text-3xl font-semibold">Administração</h1>
        <Link to="/admin/registro" className="text-sm font-semibold text-azul hover:underline">
          Registro de ações
        </Link>
      </div>
      <p className="mt-1 text-sm text-tinta-suave">Tudo o que você fizer aqui, inclusive só olhar um extrato, fica registrado.</p>

      <form onSubmit={aoEnviar} className="mt-5 flex items-end gap-2" role="search">
        <CampoTexto
          rotulo="Procurar conta"
          name="busca"
          className="flex-1"
          autoComplete="off"
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          dica="Parte do nome, e-mail, CPF ou número da conta."
        />
        <Botao type="submit" className="mb-6">
          Buscar
        </Botao>
      </form>

      {erro && <Alerta>{erro}</Alerta>}
      {dados && (
        <section aria-busy={carregando} className={`transition-opacity ${carregando ? 'opacity-50' : ''}`}>
          <p className="text-sm text-tinta-suave" aria-live="polite">
            {dados.total === 0 ? 'Nenhuma conta encontrada.' : `${dados.total} ${dados.total === 1 ? 'conta' : 'contas'}`}
          </p>
          <ul className="mt-2 divide-y divide-borda rounded-xl border border-borda bg-white">
            {dados.itens.map((conta) => (
              <li key={conta.numero}>
                <Link
                  to={`/admin/contas/${conta.numero}`}
                  className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 px-5 py-3.5 hover:bg-fundo"
                >
                  <span className="min-w-0">
                    <span className="flex flex-wrap items-center gap-2 font-medium">
                      {conta.nome}
                      <Situacao status={conta.status} />
                      {conta.admin && <span className="text-xs font-semibold text-cobre-escuro">admin</span>}
                    </span>
                    <span className="block text-sm break-all text-tinta-suave tabular-nums">
                      {conta.numero} · {conta.cpfMascarado} · {conta.email}
                    </span>
                  </span>
                  <span className="font-semibold tabular-nums">{formatarMoeda(conta.saldo)}</span>
                </Link>
              </li>
            ))}
          </ul>
          <Paginas
            pagina={pagina}
            total={dados.totalPaginas}
            irPara={(nova) => setParams({ ...(busca && { busca }), ...(nova > 1 && { pagina: String(nova) }) })}
          />
        </section>
      )}
    </div>
  )
}
