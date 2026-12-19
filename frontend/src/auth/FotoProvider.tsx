import { useEffect, useState, type ReactNode } from 'react'
import { useAuth } from './useAuth'
import { FotoContext } from './useFoto'

/**
 * Baixa a foto de perfil uma vez e a entrega para todos os avatares da tela.
 *
 * Um <img src="/api/perfil/foto"> não funcionaria: o navegador não mandaria o token.
 * Então buscamos os bytes com fetch e criamos um endereço temporário (blob:...) que aponta
 * para eles na memória.
 */
export function FotoProvider({ children }: { children: ReactNode }) {
  const { estado, requisitarAutenticado } = useAuth()
  const usuario = estado.fase === 'autenticado' ? estado.usuario : null
  // Muda quando a pessoa troca de foto (ou de conta); enquanto for igual, a foto baixada continua valendo.
  const versao = usuario?.fotoAtualizadaEm ? `${usuario.id}@${usuario.fotoAtualizadaEm}` : null
  const [foto, setFoto] = useState<{ versao: string; url: string } | null>(null)

  useEffect(() => {
    if (!versao) return
    const controle = new AbortController()
    let url: string | undefined

    requisitarAutenticado<Blob>('/perfil/foto', {
      signal: controle.signal,
      headers: { Accept: 'image/jpeg, application/json' }, // o JSON é para o caso de erro
    })
      .then((blob) => {
        if (controle.signal.aborted) return
        url = URL.createObjectURL(blob)
        setFoto({ versao, url })
      })
      .catch(() => {
        // Sem a foto, o avatar mostra as iniciais; não vale um erro na tela.
      })

    // O endereço prende a imagem na memória até ser liberado. O React chama esta limpeza
    // quando a versão muda ou quando o componente sai da tela.
    return () => {
      controle.abort()
      if (url) URL.revokeObjectURL(url)
    }
  }, [versao, requisitarAutenticado])

  return <FotoContext value={foto && foto.versao === versao ? foto.url : null}>{children}</FotoContext>
}
