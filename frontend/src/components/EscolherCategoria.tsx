import { useState } from 'react'
import type { Categoria } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { useEnvio } from '../hooks/useEnvio'
import { lerCategoria } from '../util/categorias'
import { CampoSelecao } from './CampoSelecao'
import { OpcoesDeCategoria } from './OpcoesDeCategoria'

/** Troca a categoria de uma transferência que a pessoa enviou. Salva sozinho, ao escolher. */
export function EscolherCategoria({ transacaoId, inicial }: { transacaoId: number; inicial: Categoria }) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar } = useEnvio()
  // A categoria que está salva. Se o envio falhar ela não muda, e o campo volta a mostrá-la.
  const [categoria, setCategoria] = useState(inicial)
  const [salva, setSalva] = useState(false)

  function escolher(nova: Categoria | undefined) {
    if (!nova) return
    setSalva(false)
    void enviar({}, async () => {
      await requisitarAutenticado(`/transacoes/${transacaoId}/categoria`, { method: 'PUT', corpo: { categoria: nova } })
      setCategoria(nova)
      setSalva(true)
    })
  }

  return (
    <section className="rounded-xl border border-borda bg-white px-6 py-5">
      <CampoSelecao
        rotulo="Categoria"
        name="categoria"
        value={categoria}
        disabled={enviando}
        onChange={(e) => escolher(lerCategoria(e.target.value))}
        erro={erro ?? erros.categoria}
      >
        <OpcoesDeCategoria />
      </CampoSelecao>
      <p className="mt-1.5 text-sm text-tinta-suave" aria-live="polite">
        {enviando ? 'Salvando…' : salva ? 'Categoria salva.' : 'Só você vê. Ela organiza os gráficos do Resumo.'}
      </p>
    </section>
  )
}
