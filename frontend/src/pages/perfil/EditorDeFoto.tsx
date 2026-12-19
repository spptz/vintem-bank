import { useEffect, useRef, useState, type ChangeEvent, type ReactNode } from 'react'
import type { FotoResponse } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { useFoto } from '../../auth/useFoto'
import { Avatar } from '../../components/Avatar'
import { IconeCamera } from '../../components/Icones'
import { useEnvio } from '../../hooks/useEnvio'
import { prepararFoto } from '../../util/imagem'

/** Acima disso, só abrir a imagem já poderia travar um celular mais simples. */
const TAMANHO_MAXIMO = 20 * 1024 * 1024 // 20 MB, em bytes

interface EditorDeFotoProps {
  nome: string
  /** O que aparece ao lado da foto, acima dos botões. */
  children: ReactNode
}

/** O avatar do perfil: clicar nele escolhe uma foto, mostra a prévia e só então envia. */
export function EditorDeFoto({ nome, children }: EditorDeFotoProps) {
  const { requisitarAutenticado, atualizarUsuario } = useAuth()
  const fotoAtual = useFoto()
  const { enviando, erro, enviar } = useEnvio()
  const [previa, setPrevia] = useState<{ blob: Blob; url: string } | null>(null)
  const [erroDoArquivo, setErroDoArquivo] = useState<string | null>(null)
  const seletor = useRef<HTMLInputElement>(null)

  // Libera a memória da prévia quando ela é trocada, cancelada ou salva, e ao sair da tela.
  useEffect(() => {
    if (!previa) return
    return () => URL.revokeObjectURL(previa.url)
  }, [previa])

  async function aoEscolher(evento: ChangeEvent<HTMLInputElement>) {
    const campo = evento.target
    const arquivo = campo.files?.[0]
    campo.value = '' // sem isto, escolher o mesmo arquivo de novo não dispararia o onChange
    if (!arquivo) return
    setErroDoArquivo(null)
    if (arquivo.size > TAMANHO_MAXIMO) {
      setPrevia(null)
      setErroDoArquivo('Essa imagem é grande demais. Escolha uma de até 20 MB.')
      return
    }
    try {
      const blob = await prepararFoto(arquivo)
      setPrevia({ blob, url: URL.createObjectURL(blob) })
    } catch {
      setPrevia(null)
      setErroDoArquivo('Não deu para abrir essa imagem. Tente uma foto JPEG, PNG ou WebP.')
    }
  }

  function aoSalvar() {
    if (!previa) return
    const formulario = new FormData()
    formulario.append('foto', previa.blob, 'foto.jpg')
    void enviar({}, async () => {
      const resposta = await requisitarAutenticado<FotoResponse>('/perfil/foto', { method: 'PUT', corpo: formulario })
      setPrevia(null)
      atualizarUsuario(resposta) // muda a versão da foto, e o FotoProvider baixa a nova
    })
  }

  function aoRemover() {
    void enviar({}, async () => {
      await requisitarAutenticado<void>('/perfil/foto', { method: 'DELETE' })
      atualizarUsuario({ fotoAtualizadaEm: null })
    })
  }

  const abrirSeletor = () => seletor.current?.click()

  const mensagem = erroDoArquivo ?? erro

  return (
    <div className="flex flex-col items-center gap-4 text-center sm:flex-row sm:gap-6 sm:text-left">
      {/* O campo de arquivo do navegador é difícil de estilizar: fica escondido, e os botões o acionam. */}
      <input ref={seletor} type="file" accept="image/jpeg,image/png,image/webp" onChange={aoEscolher} hidden />

      <button
        type="button"
        onClick={abrirSeletor}
        disabled={enviando}
        aria-label={fotoAtual ? 'Trocar foto de perfil' : 'Adicionar foto de perfil'}
        className="group relative shrink-0 rounded-full disabled:opacity-60"
      >
        <Avatar nome={nome} foto={previa?.url ?? fotoAtual} className="size-24 text-3xl" />
        <span className="absolute -right-0.5 -bottom-0.5 grid size-9 place-items-center rounded-full border-2 border-marinho bg-white text-azul transition-colors group-hover:bg-azul-claro">
          <IconeCamera className="size-4.5" />
        </span>
      </button>

      <div className="min-w-0">
        {children}

        {/* sm:-ml-3 alinha o texto do botão, que tem espaço interno, com o nome acima. */}
        <div className={`mt-2 flex justify-center gap-1 sm:justify-start ${previa ? '' : 'sm:-ml-3'}`}>
          {previa ? (
            <>
              <BotaoPequeno destaque onClick={aoSalvar} disabled={enviando}>
                {enviando ? 'Salvando…' : 'Salvar foto'}
              </BotaoPequeno>
              <BotaoPequeno onClick={() => setPrevia(null)} disabled={enviando}>
                Cancelar
              </BotaoPequeno>
            </>
          ) : (
            <>
              <BotaoPequeno onClick={abrirSeletor} disabled={enviando}>
                {fotoAtual ? 'Trocar foto' : 'Adicionar foto'}
              </BotaoPequeno>
              {fotoAtual && (
                <BotaoPequeno onClick={aoRemover} disabled={enviando}>
                  {enviando ? 'Removendo…' : 'Remover'}
                </BotaoPequeno>
              )}
            </>
          )}
        </div>

        {mensagem && (
          <p role="alert" className="mt-2 rounded-lg bg-erro-claro px-3 py-2 text-sm text-erro">
            {mensagem}
          </p>
        )}
      </div>
    </div>
  )
}

interface BotaoPequenoProps {
  destaque?: boolean
  onClick: () => void
  disabled: boolean
  children: string
}

function BotaoPequeno({ destaque = false, ...resto }: BotaoPequenoProps) {
  return (
    <button
      type="button"
      {...resto}
      className={`h-9 rounded-lg px-3 text-sm font-semibold transition-colors disabled:opacity-60 ${
        destaque ? 'bg-white text-marinho hover:bg-azul-claro' : 'text-sobre-marinho hover:bg-white/10 hover:text-white'
      }`}
    />
  )
}
