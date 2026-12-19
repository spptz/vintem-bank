import { useCallback, useRef, useState } from 'react'
import { ErroDaApi } from '../api/cliente'

/**
 * Tudo o que se repete ao enviar um formulário: o estado "enviando", o erro geral,
 * os erros de cada campo e a trava contra clique duplo.
 *
 * É um hook próprio: uma função que começa com "use" e combina outros hooks.
 * Cada componente que a chama ganha a sua cópia do estado; nada é compartilhado entre telas.
 */
export function useEnvio() {
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [erros, setErros] = useState<Record<string, string | undefined>>({})
  const emAndamento = useRef(false)

  /**
   * @param validacao erros achados antes de enviar ({} se não houver); se houver algum, nada é enviado
   * @param acao      o pedido à API e o que fazer quando ele der certo
   */
  const enviar = useCallback(
    async (validacao: Record<string, string | undefined>, acao: () => Promise<void>) => {
      if (emAndamento.current) return
      setErro(null)
      setErros(validacao)
      if (Object.values(validacao).some(Boolean)) return

      emAndamento.current = true
      setEnviando(true)
      try {
        await acao()
      } catch (e) {
        const daApi = e instanceof ErroDaApi ? e : null
        const temCampos = daApi !== null && Object.keys(daApi.campos).length > 0
        setErros(daApi?.campos ?? {})
        // Com o erro já ao lado do campo, o aviso geral só repetiria a mensagem.
        setErro(temCampos ? null : (daApi?.message ?? 'Algo deu errado. Tente de novo.'))
      } finally {
        emAndamento.current = false
        setEnviando(false)
      }
    },
    [],
  )

  /** Some com o erro de um campo assim que a pessoa começa a corrigi-lo. */
  const limparErro = useCallback((campo: string) => {
    setErros((atual) => ({ ...atual, [campo]: undefined }))
  }, [])

  return { enviando, erro, erros, enviar, limparErro }
}
