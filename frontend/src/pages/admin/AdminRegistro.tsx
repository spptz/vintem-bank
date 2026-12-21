import { useCallback, useState } from 'react'
import type { AcoesAdmin } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { useDados } from '../../hooks/useDados'
import { LinhaDeAcao, Paginas } from './comum'

/** /admin/registro — tudo o que os administradores fizeram, do mais recente para o mais antigo. */
export function AdminRegistro() {
  const { requisitarAutenticado } = useAuth()
  const [pagina, setPagina] = useState(1)
  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<AcoesAdmin>(`/admin/acoes?pagina=${pagina}`, { signal: sinal }),
    [requisitarAutenticado, pagina],
  )
  const { dados, erro, carregando } = useDados(buscar)

  return (
    <div className="mx-auto max-w-3xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Registro de ações" voltarPara="/admin" />
      <p className="mt-1 text-sm text-tinta-suave">Não pode ser alterado nem apagado, nem por um administrador.</p>
      {erro && <Alerta>{erro}</Alerta>}
      {dados && (
        <>
          <ul className={`mt-5 divide-y divide-borda rounded-xl border border-borda bg-white px-5 ${carregando ? 'opacity-50' : ''}`}>
            {dados.itens.length === 0 && <li className="py-6 text-sm text-tinta-suave">Nada por aqui ainda.</li>}
            {dados.itens.map((acao) => (
              <LinhaDeAcao key={acao.id} acao={acao} />
            ))}
          </ul>
          <Paginas pagina={pagina} total={dados.totalPaginas} irPara={setPagina} />
        </>
      )}
    </div>
  )
}
